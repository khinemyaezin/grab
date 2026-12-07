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
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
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

    @Mock
    private PlatformTransactionManager transactionManager;

    @Mock
    private WorkflowStepReceiptRepository receiptRepository;

    @Mock
    private DomainEventProducer domainEventProducer;

    @Mock
    private CompensableStepHandler<CreateReq, CreateRes, DeleteUndo> createHandler;

    @Mock
    private WorkflowStepHandler<String, String> checkHandler;

    @Mock
    private WorkflowStepHandler<CreateReq, CreateRes> nonCompensableHandler;

    @Mock
    private CompensableStepHandler<String, String, Void> compensableCheckHandler;

    @Test
    void handle_forwardReplayCompensationAndForeign_routesAndPersistsExpectedOutcomes() {
        stubSimpleTransactions();
        Id productId = new CommonId("prod-1");
        Id merchantId = new CommonId("merchant-1");
        CreateReq request = new CreateReq(merchantId, "Shoe");
        CreateRes response = new CreateRes(productId);
        String responseJson = codec.writeTyped(response);
        WorkflowStepReceipt storedReceipt = new WorkflowStepReceipt(
                "exec-1:forward:create",
                "catalog.create",
                WorkflowPhase.FORWARD,
                WorkflowSignalOutcome.SUCCEEDED,
                responseJson,
                WorkflowFailureClassification.UNCLASSIFIED,
                null,
                null,
                NOW
        );

        when(createHandler.descriptor()).thenReturn(CREATE_DESCRIPTOR);
        doReturn(CHECK_DESCRIPTOR).when(checkHandler).descriptor();
        when(createHandler.invoke(eq(request), any(StepCall.class))).thenReturn(response);
        when(checkHandler.invoke(eq("sku-1"), any(StepCall.class))).thenReturn("ok:sku-1");

        when(receiptRepository.findByLogicalOperationId("exec-1:forward:create"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(storedReceipt));
        when(receiptRepository.findByLogicalOperationId("exec-1:compensation:create"))
                .thenReturn(Optional.empty());
        when(receiptRepository.findByLogicalOperationId("exec-1:forward:check"))
                .thenReturn(Optional.empty());
        when(receiptRepository.saveIfAbsent(any(WorkflowStepReceipt.class))).thenReturn(true);

        WorkflowStepDispatchExecutor executor = createExecutor(List.of(createHandler, checkHandler));

        String reqJson = codec.writeTyped(request);
        WorkflowTaskDispatchEvent first = dispatch(
                "catalog.create", "exec-1:forward:create", "att-1", 1, WorkflowPhase.FORWARD, reqJson
        );
        WorkflowTaskDispatchEvent replay = dispatch(
                "catalog.create", "exec-1:forward:create", "att-2", 2, WorkflowPhase.FORWARD, reqJson
        );
        DeleteUndo undoPayload = new DeleteUndo(merchantId, productId);
        String undoJson = codec.writeTyped(undoPayload);
        WorkflowTaskDispatchEvent undo = dispatch(
                "catalog.delete", "exec-1:compensation:create", "catt-1", 1, WorkflowPhase.COMPENSATION, undoJson
        );
        String checkJson = codec.writeTyped("sku-1");
        WorkflowTaskDispatchEvent check = dispatch(
                "catalog.check", "exec-1:forward:check", "chk-1", 1, WorkflowPhase.FORWARD, checkJson
        );
        WorkflowTaskDispatchEvent foreign = dispatch(
                "sales.assert", "exec-1:forward:sales", "s-1", 1, WorkflowPhase.FORWARD, "{}"
        );

        assertTrue(executor.handle(first));
        assertTrue(executor.handle(replay));
        assertTrue(executor.handle(undo));
        assertTrue(executor.handle(check));
        assertFalse(executor.handle(foreign));

        verify(createHandler, times(1)).invoke(eq(request), any(StepCall.class));
        verify(createHandler, times(1)).compensate(eq(undoPayload), any(StepCall.class));
        verify(checkHandler, times(1)).invoke(eq("sku-1"), any(StepCall.class));

        List<WorkflowTaskOutcomeEvent> published = capturePublishedOutcomes(4);
        WorkflowTaskOutcomeEvent out1 = published.get(0);
        WorkflowTaskOutcomeEvent out2 = published.get(1);
        WorkflowTaskOutcomeEvent undoOut = published.get(2);
        WorkflowTaskOutcomeEvent checkOut = published.get(3);

        assertEquals(WorkflowSignalOutcome.SUCCEEDED, out1.outcome());
        assertEquals(response, codec.readTyped(out1.payloadJson(), CreateRes.class));
        assertEquals("att-2", out2.attemptId());
        assertEquals(2, out2.attempt());
        assertEquals(out1.payloadJson(), out2.payloadJson());
        assertEquals(WorkflowSignalOutcome.SUCCEEDED, undoOut.outcome());
        assertEquals(WorkflowUnit.INSTANCE, codec.readTyped(undoOut.payloadJson(), WorkflowUnit.class));
        assertEquals("ok:sku-1", codec.readTyped(checkOut.payloadJson(), String.class));
    }

    @Test
    void handle_domainAndTransientErrors_classifiesNonRetryableAndRetryable() {
        stubSimpleTransactions();
        Id productId = new CommonId("prod-2");
        Id merchantId = new CommonId("merchant-1");
        CreateReq badReq = new CreateReq(merchantId, "BAD");
        CreateReq goodReq = new CreateReq(merchantId, "GOOD");

        when(createHandler.descriptor()).thenReturn(CREATE_DESCRIPTOR);
        when(createHandler.invoke(eq(badReq), any(StepCall.class))).thenThrow(new SampleDomainException());
        when(createHandler.invoke(eq(goodReq), any(StepCall.class)))
                .thenThrow(new IllegalStateException("db lock timeout"))
                .thenReturn(new CreateRes(productId));
        when(receiptRepository.findByLogicalOperationId(any())).thenReturn(Optional.empty());
        when(receiptRepository.saveIfAbsent(any(WorkflowStepReceipt.class))).thenReturn(true);

        WorkflowStepDispatchExecutor executor = createExecutor(List.of(createHandler));

        String badJson = codec.writeTyped(badReq);
        String goodJson = codec.writeTyped(goodReq);
        executor.handle(dispatch("catalog.create", "op-bad", "att-1", 1, WorkflowPhase.FORWARD, badJson));
        executor.handle(dispatch("catalog.create", "op-retry", "att-1", 1, WorkflowPhase.FORWARD, goodJson));
        executor.handle(dispatch("catalog.create", "op-retry", "att-2", 2, WorkflowPhase.FORWARD, goodJson));

        List<WorkflowTaskOutcomeEvent> published = capturePublishedOutcomes(3);
        WorkflowTaskOutcomeEvent badOut = published.get(0);
        WorkflowTaskOutcomeEvent retryOut = published.get(1);
        WorkflowTaskOutcomeEvent recoveredOut = published.get(2);

        assertEquals(WorkflowSignalOutcome.FAILED, badOut.outcome());
        assertEquals(WorkflowFailureClassification.NON_RETRYABLE, badOut.failureClassification());
        assertEquals("catalog.invalid_name", badOut.errorCode());
        assertEquals(WorkflowSignalOutcome.FAILED, retryOut.outcome());
        assertEquals(WorkflowFailureClassification.RETRYABLE, retryOut.failureClassification());
        assertEquals(WorkflowSignalOutcome.SUCCEEDED, recoveredOut.outcome());
        verify(receiptRepository, times(2)).saveIfAbsent(any(WorkflowStepReceipt.class));
    }

    @Test
    void handle_domainExceptionInternalCategory_classifiesAsRetryableWithoutReceipt() {
        stubSimpleTransactions();
        Id productId = new CommonId("prod-3");
        Id merchantId = new CommonId("merchant-1");
        CreateReq request = new CreateReq(merchantId, "Retryable");

        when(createHandler.descriptor()).thenReturn(CREATE_DESCRIPTOR);
        when(createHandler.invoke(eq(request), any(StepCall.class)))
                .thenThrow(new SampleInternalDomainException())
                .thenReturn(new CreateRes(productId));
        when(receiptRepository.findByLogicalOperationId("op-internal")).thenReturn(Optional.empty());
        when(receiptRepository.saveIfAbsent(any(WorkflowStepReceipt.class))).thenReturn(true);

        WorkflowStepDispatchExecutor executor = createExecutor(List.of(createHandler));

        String reqJson = codec.writeTyped(request);
        executor.handle(dispatch("catalog.create", "op-internal", "att-1", 1, WorkflowPhase.FORWARD, reqJson));
        executor.handle(dispatch("catalog.create", "op-internal", "att-2", 2, WorkflowPhase.FORWARD, reqJson));

        List<WorkflowTaskOutcomeEvent> published = capturePublishedOutcomes(2);
        WorkflowTaskOutcomeEvent firstOut = published.get(0);
        WorkflowTaskOutcomeEvent secondOut = published.get(1);

        assertEquals(WorkflowSignalOutcome.FAILED, firstOut.outcome());
        assertEquals(WorkflowFailureClassification.RETRYABLE, firstOut.failureClassification());
        assertEquals("catalog.infra.persistence_internal", firstOut.errorCode());
        assertEquals(WorkflowSignalOutcome.SUCCEEDED, secondOut.outcome());
        verify(receiptRepository, times(1)).saveIfAbsent(any(WorkflowStepReceipt.class));
    }

    @Test
    void handle_malformedPayloadJson_classifiesAsNonRetryableWithReceipt() {
        stubSimpleTransactions();
        doReturn(CHECK_DESCRIPTOR).when(checkHandler).descriptor();
        when(receiptRepository.findByLogicalOperationId("op-corrupt")).thenReturn(Optional.empty());
        when(receiptRepository.saveIfAbsent(any(WorkflowStepReceipt.class))).thenReturn(true);

        WorkflowStepDispatchExecutor executor = createExecutor(List.of(checkHandler));

        WorkflowTaskDispatchEvent badEvent = dispatch(
                "catalog.check",
                "op-corrupt",
                "att-1",
                1,
                WorkflowPhase.FORWARD,
                "{not-valid-json"
        );
        executor.handle(badEvent);

        List<WorkflowTaskOutcomeEvent> published = capturePublishedOutcomes(1);
        WorkflowTaskOutcomeEvent outcome = published.get(0);
        assertEquals(WorkflowSignalOutcome.FAILED, outcome.outcome());
        assertEquals(WorkflowFailureClassification.NON_RETRYABLE, outcome.failureClassification());
        assertEquals("workflow.participant.invalid_payload", outcome.errorCode());
        verify(checkHandler, never()).invoke(any(), any());
        verify(receiptRepository, times(1)).saveIfAbsent(any(WorkflowStepReceipt.class));
    }

    @Test
    void handle_nonRetryableConcurrentReceiptRace_rollsBackAndReplaysInFreshTransaction() {
        String winnerJson = codec.writeTyped("winner-result");
        WorkflowStepReceipt winnerReceipt = new WorkflowStepReceipt(
                "op-race-fail",
                "catalog.check",
                WorkflowPhase.FORWARD,
                WorkflowSignalOutcome.SUCCEEDED,
                winnerJson,
                WorkflowFailureClassification.UNCLASSIFIED,
                null,
                null,
                NOW
        );
        AtomicBoolean txAborted = new AtomicBoolean(false);

        when(transactionManager.getTransaction(any(TransactionDefinition.class))).thenAnswer(invocation -> {
            txAborted.set(false);
            return new SimpleTransactionStatus();
        });
        doAnswer(invocation -> {
            if (txAborted.get()) {
                throw new IllegalStateException("Attempted commit on aborted PostgreSQL transaction");
            }
            return null;
        }).when(transactionManager).commit(any(TransactionStatus.class));
        doAnswer(invocation -> {
            txAborted.set(false);
            return null;
        }).when(transactionManager).rollback(any(TransactionStatus.class));

        doReturn(CHECK_DESCRIPTOR).when(checkHandler).descriptor();
        when(checkHandler.invoke(eq("sku-race"), any(StepCall.class))).thenThrow(new SampleDomainException());
        when(receiptRepository.findByLogicalOperationId("op-race-fail"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.empty())
                .thenAnswer(invocation -> {
                    if (txAborted.get()) {
                        throw new IllegalStateException("PostgreSQL 25P02: current transaction is aborted");
                    }
                    return Optional.of(winnerReceipt);
                });
        when(receiptRepository.saveIfAbsent(any(WorkflowStepReceipt.class))).thenAnswer(invocation -> {
            txAborted.set(true);
            return false;
        });

        WorkflowStepDispatchExecutor executor = createExecutor(List.of(checkHandler));

        String reqJson = codec.writeTyped("sku-race");
        WorkflowTaskDispatchEvent event = dispatch(
                "catalog.check",
                "op-race-fail",
                "att-1",
                1,
                WorkflowPhase.FORWARD,
                reqJson
        );
        assertTrue(executor.handle(event));

        List<WorkflowTaskOutcomeEvent> published = capturePublishedOutcomes(1);
        WorkflowTaskOutcomeEvent replayed = published.get(0);
        assertEquals(WorkflowSignalOutcome.SUCCEEDED, replayed.outcome());
        assertEquals("winner-result", codec.readTyped(replayed.payloadJson(), String.class));
        verify(transactionManager, times(2)).rollback(any(TransactionStatus.class));
        verify(transactionManager, times(1)).commit(any(TransactionStatus.class));
    }

    @Test
    void constructor_mismatchedCompensableDescriptorAndHandler_throwsIllegalArgument() {
        doReturn(CREATE_DESCRIPTOR).when(nonCompensableHandler).descriptor();
        when(compensableCheckHandler.descriptor()).thenReturn(CHECK_DESCRIPTOR);

        assertThrows(
                IllegalArgumentException.class,
                () -> createExecutor(List.of(nonCompensableHandler))
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> createExecutor(List.of(compensableCheckHandler))
        );
    }

    private void stubSimpleTransactions() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenAnswer(invocation -> new SimpleTransactionStatus());
    }

    private WorkflowStepDispatchExecutor createExecutor(List<WorkflowStepHandler<?, ?>> handlers) {
        return new WorkflowStepDispatchExecutor(
                "catalog",
                handlers,
                transactionManager,
                receiptRepository,
                domainEventProducer,
                codec,
                CLOCK
        );
    }

    @SuppressWarnings("unchecked")
    private List<WorkflowTaskOutcomeEvent> capturePublishedOutcomes(int expectedInvocations) {
        ArgumentCaptor<List<Event>> captor = ArgumentCaptor.forClass(List.class);
        verify(domainEventProducer, times(expectedInvocations))
                .produce(eq("catalog"), eq("exec-1"), captor.capture());
        return captor.getAllValues().stream()
                .flatMap(List::stream)
                .map(WorkflowTaskOutcomeEvent.class::cast)
                .toList();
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

    private static final class SampleInternalDomainException extends DomainException {
        private SampleInternalDomainException() {
            super(new MessageSource() {
                @Override
                public ErrorCategory kind() {
                    return ErrorCategory.INTERNAL;
                }

                @Override
                public String code() {
                    return "catalog.infra.persistence_internal";
                }

                @Override
                public Map<String, Object> args() {
                    return Map.of();
                }
            }, "Database lock timeout");
        }
    }
}
