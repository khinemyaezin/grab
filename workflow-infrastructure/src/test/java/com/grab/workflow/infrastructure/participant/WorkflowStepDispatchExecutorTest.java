package com.grab.workflow.infrastructure.participant;

import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.exception.MessageSource;
import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import com.grab.framework.workflow.WorkflowFailureClassification;
import com.grab.framework.workflow.WorkflowPayloadCodec;
import com.grab.framework.workflow.WorkflowPhase;
import com.grab.framework.workflow.WorkflowSignalOutcome;
import com.grab.framework.workflow.WorkflowStepDescriptor;
import com.grab.framework.workflow.WorkflowTaskDispatchEvent;
import com.grab.framework.workflow.WorkflowTaskOutcomeEvent;
import com.grab.framework.workflow.WorkflowUnit;
import com.grab.framework.workflow.participant.StepCall;
import com.grab.framework.workflow.participant.WorkflowStepHandler;
import com.grab.framework.workflow.participant.WorkflowStepReceipt;
import com.grab.framework.workflow.participant.WorkflowStepReceiptStore;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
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

    private final WorkflowPayloadCodec codec = new JacksonWorkflowPayloadCodec();

    @Test
    void executesForwardReplaysDuplicateAndExecutesCompactCompensation() {
        AtomicInteger invokeCount = new AtomicInteger();
        AtomicInteger undoCount = new AtomicInteger();
        List<DeleteUndo> undone = new ArrayList<>();
        Id productId = new CommonId("prod-1");
        Id merchantId = new CommonId("merchant-1");

        WorkflowStepHandler<CreateReq, CreateRes, DeleteUndo> handler = new WorkflowStepHandler<>() {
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

        InMemoryReceiptStore receiptStore = new InMemoryReceiptStore();
        List<WorkflowTaskOutcomeEvent> published = new ArrayList<>();
        WorkflowStepDispatchExecutor executor = createExecutor(List.of(handler), receiptStore, published);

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

        String differentReqJson = codec.writeTyped(new CreateReq(merchantId, "Hat"));
        WorkflowTaskDispatchEvent conflict = dispatch("catalog.create", "exec-1:forward:create", "att-3", 3, WorkflowPhase.FORWARD, differentReqJson);
        assertTrue(executor.handle(conflict));
        assertEquals(1, invokeCount.get());
        WorkflowTaskOutcomeEvent conflictOut = published.get(2);
        assertEquals(WorkflowSignalOutcome.FAILED, conflictOut.outcome());
        assertEquals(WorkflowFailureClassification.NON_RETRYABLE, conflictOut.failureClassification());
        assertEquals("workflow.participant.idempotency_conflict", conflictOut.errorCode());

        String undoJson = codec.writeTyped(new DeleteUndo(merchantId, productId));
        WorkflowTaskDispatchEvent undo = dispatch("catalog.delete", "exec-1:compensation:create", "catt-1", 1, WorkflowPhase.COMPENSATION, undoJson);
        assertTrue(executor.handle(undo));
        assertEquals(1, undoCount.get());
        assertEquals(List.of(new DeleteUndo(merchantId, productId)), undone);
        WorkflowTaskOutcomeEvent undoOut = published.get(3);
        assertEquals(WorkflowSignalOutcome.SUCCEEDED, undoOut.outcome());
        assertEquals(WorkflowUnit.INSTANCE, codec.readTyped(undoOut.payloadJson(), WorkflowUnit.class));

        WorkflowTaskDispatchEvent foreign = dispatch("sales.assert", "exec-1:forward:sales", "s-1", 1, WorkflowPhase.FORWARD, "{}");
        assertFalse(executor.handle(foreign));
        assertEquals(4, published.size());
    }

    @Test
    void classifiesDomainExceptionsAsNonRetryableAndTransientErrorsAsRetryable() {
        AtomicBoolean failTransient = new AtomicBoolean(true);
        Id productId = new CommonId("prod-2");
        Id merchantId = new CommonId("merchant-1");

        WorkflowStepHandler<CreateReq, CreateRes, DeleteUndo> handler = new WorkflowStepHandler<>() {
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

        InMemoryReceiptStore receiptStore = new InMemoryReceiptStore();
        List<WorkflowTaskOutcomeEvent> published = new ArrayList<>();
        WorkflowStepDispatchExecutor executor = createExecutor(List.of(handler), receiptStore, published);

        String badJson = codec.writeTyped(new CreateReq(merchantId, "BAD"));
        executor.handle(dispatch("catalog.create", "op-bad", "att-1", 1, WorkflowPhase.FORWARD, badJson));
        WorkflowTaskOutcomeEvent badOut = published.get(0);
        assertEquals(WorkflowSignalOutcome.FAILED, badOut.outcome());
        assertEquals(WorkflowFailureClassification.NON_RETRYABLE, badOut.failureClassification());
        assertEquals("catalog.invalid_name", badOut.errorCode());
        assertTrue(receiptStore.findByLogicalOperationId("op-bad").isPresent());

        String okJson = codec.writeTyped(new CreateReq(merchantId, "GOOD"));
        executor.handle(dispatch("catalog.create", "op-retry", "att-1", 1, WorkflowPhase.FORWARD, okJson));
        WorkflowTaskOutcomeEvent retryOut = published.get(1);
        assertEquals(WorkflowSignalOutcome.FAILED, retryOut.outcome());
        assertEquals(WorkflowFailureClassification.RETRYABLE, retryOut.failureClassification());
        assertTrue(receiptStore.findByLogicalOperationId("op-retry").isEmpty());

        executor.handle(dispatch("catalog.create", "op-retry", "att-2", 2, WorkflowPhase.FORWARD, okJson));
        WorkflowTaskOutcomeEvent recoveredOut = published.get(2);
        assertEquals(WorkflowSignalOutcome.SUCCEEDED, recoveredOut.outcome());
        assertTrue(receiptStore.findByLogicalOperationId("op-retry").isPresent());
    }

    private WorkflowStepDispatchExecutor createExecutor(
            List<WorkflowStepHandler<?, ?, ?>> handlers,
            WorkflowStepReceiptStore receiptStore,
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
                receiptStore,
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

    private static final class InMemoryReceiptStore implements WorkflowStepReceiptStore {

        private final Map<String, WorkflowStepReceipt> receipts = new LinkedHashMap<>();

        @Override
        public Optional<WorkflowStepReceipt> findByLogicalOperationId(String logicalOperationId) {
            return Optional.ofNullable(receipts.get(logicalOperationId));
        }

        @Override
        public boolean saveIfAbsent(WorkflowStepReceipt receipt) {
            return receipts.putIfAbsent(receipt.logicalOperationId(), receipt) == null;
        }

        @Override
        public int deleteRecordedBefore(Instant cutoff, int batchSize) {
            return 0;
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
