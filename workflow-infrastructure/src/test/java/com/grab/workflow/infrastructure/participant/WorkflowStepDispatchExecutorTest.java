package com.grab.workflow.infrastructure.participant;

import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.exception.MessageSource;
import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import com.grab.workflow.infrastructure.event.WorkflowTaskDispatchEvent;
import com.grab.workflow.infrastructure.event.WorkflowTaskOutcomeEvent;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.core.status.WorkflowFailureClassification;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.status.WorkflowSignalOutcome;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.CompensableStepHandler;
import io.workflow.domain.participant.handler.StepCall;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import io.workflow.domain.participant.receipt.WorkflowStepReceipt;
import io.workflow.domain.participant.receipt.WorkflowStepReceiptRepository;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkflowStepDispatchExecutorTest {

    private static final Instant NOW = Instant.parse("2026-12-06T00:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private static final WorkflowStepDescriptor<CreateReq, CreateRes, DeleteUndo> CREATE_DESCRIPTOR =
            WorkflowStepDescriptor.compensable(
                    "catalog.create",
                    CreateReq.class,
                    CreateRes.class,
                    "catalog.delete",
                    DeleteUndo.class,
                    (req, res) -> new DeleteUndo(req.merchantId(), res.productId())
            );

    private static final WorkflowStepDescriptor<String, String, Void> CHECK_DESCRIPTOR =
            WorkflowStepDescriptor.assertion("catalog.check", String.class, String.class);

    private final JacksonWorkflowPayloadCodec codec = new JacksonWorkflowPayloadCodec();

    @Test
    void executesForwardReplaysDuplicateAndExecutesCompactCompensation() {
        AtomicInteger invokeCount = new AtomicInteger();
        AtomicInteger undoCount = new AtomicInteger();
        List<DeleteUndo> undone = new ArrayList<>();
        Id productId = new CommonId("prod-1");
        Id merchantId = new CommonId("merchant-1");

        CompensableStepHandler<CreateReq, CreateRes, DeleteUndo> handler = new CompensableStepHandler<>() {
            @Override
            public WorkflowStepDescriptor<CreateReq, CreateRes, DeleteUndo> descriptor() {
                return CREATE_DESCRIPTOR;
            }

            @Override
            public CreateRes invoke(CreateReq request, StepCall call) {
                invokeCount.incrementAndGet();
                return new CreateRes(productId);
            }

            @Override
            public void compensate(DeleteUndo undoPayload, StepCall call) {
                undoCount.incrementAndGet();
                undone.add(undoPayload);
            }
        };

        WorkflowStepHandler<String, String> readOnlyHandler = new WorkflowStepHandler<>() {
            @Override
            public WorkflowStepDescriptor<String, String, ?> descriptor() {
                return CHECK_DESCRIPTOR;
            }

            @Override
            public String invoke(String request, StepCall call) {
                return "ok:" + request;
            }
        };

        InMemoryReceiptRepository receiptRepo = new InMemoryReceiptRepository();
        List<WorkflowTaskOutcomeEvent> published = new ArrayList<>();
        WorkflowStepDispatchExecutor executor = createExecutor(List.of(handler, readOnlyHandler), receiptRepo, published);

        String reqJson = codec.writeTyped(new CreateReq(merchantId, "Shoe"));
        WorkflowTaskDispatchEvent first = dispatch("catalog.create", "exec-1:forward:create", "att-1", 1, WorkflowPhase.FORWARD, reqJson);
        assertTrue(executor.handle(first));
        assertEquals(1, invokeCount.get());
        assertEquals(1, published.size());
        WorkflowTaskOutcomeEvent out1 = published.get(0);
        assertEquals(WorkflowSignalOutcome.SUCCEEDED, out1.outcome());
        assertEquals(new CreateRes(productId), codec.readTyped(out1.payloadJson(), CreateRes.class));

        WorkflowTaskDispatchEvent replay = dispatch("catalog.create", "exec-1:forward:create", "att-2", 2, WorkflowPhase.FORWARD, reqJson);
        assertTrue(executor.handle(replay));
        assertEquals(1, invokeCount.get());
        assertEquals(2, published.size());
        WorkflowTaskOutcomeEvent out2 = published.get(1);
        assertEquals("att-2", out2.attemptId());
        assertEquals(2, out2.attempt());
        assertEquals(out1.payloadJson(), out2.payloadJson());

        String undoJson = codec.writeTyped(new DeleteUndo(merchantId, productId));
        WorkflowTaskDispatchEvent undo = dispatch("catalog.delete", "exec-1:compensation:create", "catt-1", 1, WorkflowPhase.COMPENSATION, undoJson);
        assertTrue(executor.handle(undo));
        assertEquals(1, undoCount.get());
        assertEquals(List.of(new DeleteUndo(merchantId, productId)), undone);
        WorkflowTaskOutcomeEvent undoOut = published.get(2);
        assertEquals(WorkflowSignalOutcome.SUCCEEDED, undoOut.outcome());
        assertEquals(WorkflowUnit.INSTANCE, codec.readTyped(undoOut.payloadJson(), WorkflowUnit.class));

        WorkflowTaskDispatchEvent check = dispatch("catalog.check", "exec-1:forward:check", "chk-1", 1, WorkflowPhase.FORWARD, codec.writeTyped("sku-1"));
        assertTrue(executor.handle(check));
        assertEquals("ok:sku-1", codec.readTyped(published.get(3).payloadJson(), String.class));

        WorkflowTaskDispatchEvent foreign = dispatch("sales.assert", "exec-1:forward:sales", "s-1", 1, WorkflowPhase.FORWARD, "{}");
        assertFalse(executor.handle(foreign));
        assertEquals(4, published.size());
    }

    @Test
    void classifiesDomainExceptionsAsNonRetryableAndTransientErrorsAsRetryable() {
        AtomicBoolean failTransient = new AtomicBoolean(true);
        Id productId = new CommonId("prod-2");
        Id merchantId = new CommonId("merchant-1");

        CompensableStepHandler<CreateReq, CreateRes, DeleteUndo> handler = new CompensableStepHandler<>() {
            @Override
            public WorkflowStepDescriptor<CreateReq, CreateRes, DeleteUndo> descriptor() {
                return CREATE_DESCRIPTOR;
            }

            @Override
            public CreateRes invoke(CreateReq request, StepCall call) {
                if ("BAD".equals(request.name())) {
                    throw new SampleDomainException();
                }
                if (failTransient.getAndSet(false)) {
                    throw new IllegalStateException("db lock timeout");
                }
                return new CreateRes(productId);
            }

            @Override
            public void compensate(DeleteUndo undoPayload, StepCall call) {
            }
        };

        InMemoryReceiptRepository receiptRepo = new InMemoryReceiptRepository();
        List<WorkflowTaskOutcomeEvent> published = new ArrayList<>();
        WorkflowStepDispatchExecutor executor = createExecutor(List.of(handler), receiptRepo, published);

        String badJson = codec.writeTyped(new CreateReq(merchantId, "BAD"));
        executor.handle(dispatch("catalog.create", "op-bad", "att-1", 1, WorkflowPhase.FORWARD, badJson));
        WorkflowTaskOutcomeEvent badOut = published.get(0);
        assertEquals(WorkflowSignalOutcome.FAILED, badOut.outcome());
        assertEquals(WorkflowFailureClassification.NON_RETRYABLE, badOut.failureClassification());
        assertEquals("catalog.invalid_name", badOut.errorCode());
        assertTrue(receiptRepo.findByLogicalOperationId("op-bad").isPresent());

        String okJson = codec.writeTyped(new CreateReq(merchantId, "GOOD"));
        executor.handle(dispatch("catalog.create", "op-retry", "att-1", 1, WorkflowPhase.FORWARD, okJson));
        WorkflowTaskOutcomeEvent retryOut = published.get(1);
        assertEquals(WorkflowSignalOutcome.FAILED, retryOut.outcome());
        assertEquals(WorkflowFailureClassification.RETRYABLE, retryOut.failureClassification());
        assertTrue(receiptRepo.findByLogicalOperationId("op-retry").isEmpty());

        executor.handle(dispatch("catalog.create", "op-retry", "att-2", 2, WorkflowPhase.FORWARD, okJson));
        WorkflowTaskOutcomeEvent recoveredOut = published.get(2);
        assertEquals(WorkflowSignalOutcome.SUCCEEDED, recoveredOut.outcome());
        assertTrue(receiptRepo.findByLogicalOperationId("op-retry").isPresent());
    }

    private WorkflowStepDispatchExecutor createExecutor(
            List<WorkflowStepHandler<?, ?>> handlers,
            WorkflowStepReceiptRepository receiptRepository,
            List<WorkflowTaskOutcomeEvent> published
    ) {
        DomainEventProducer producer = (aggregateType, aggregateId, events) -> {
            for (Event event : events) {
                published.add((WorkflowTaskOutcomeEvent) event);
            }
        };
        return new WorkflowStepDispatchExecutor(
                "catalog",
                handlers,
                new NoOpTransactionManager(),
                receiptRepository,
                producer,
                codec,
                CLOCK
        );
    }

    private static WorkflowTaskDispatchEvent dispatch(
            String operation,
            String logicalOperationId,
            String attemptId,
            int attempt,
            WorkflowPhase phase,
            String payloadJson
    ) {
        return new WorkflowTaskDispatchEvent(
                "merchant-1",
                "create-sellable-product",
                1,
                1,
                "exec-1",
                "create-product",
                operation,
                logicalOperationId,
                attemptId,
                attempt,
                phase,
                payloadJson
        );
    }

    public record CreateReq(Id merchantId, String name) {
    }

    public record CreateRes(Id productId) {
    }

    public record DeleteUndo(Id merchantId, Id productId) {
    }

    private static final class SampleDomainException extends DomainException {
        private SampleDomainException() {
            super(new MessageSource() {
                @Override
                public ErrorCategory kind() {
                    return ErrorCategory.BAD_REQUEST;
                }

                @Override
                public String code() {
                    return "catalog.invalid_name";
                }

                @Override
                public Map<String, Object> args() {
                    return Map.of();
                }
            }, "Invalid product name");
        }
    }

    private static final class InMemoryReceiptRepository implements WorkflowStepReceiptRepository {

        private final Map<String, WorkflowStepReceipt> receipts = new LinkedHashMap<>();

        @Override
        public Optional<WorkflowStepReceipt> findByLogicalOperationId(String logicalOperationId) {
            return Optional.ofNullable(receipts.get(logicalOperationId));
        }

        @Override
        public boolean saveIfAbsent(WorkflowStepReceipt receipt) {
            return receipts.putIfAbsent(receipt.logicalOperationId(), receipt) == null;
        }
    }

    private static final class NoOpTransactionManager implements PlatformTransactionManager {

        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus status) {
        }

        @Override
        public void rollback(TransactionStatus status) {
        }
    }
}
