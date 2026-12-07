package com.grab.workflow.infrastructure.participant;

import com.grab.framework.event.DomainEventProducer;
import com.grab.workflow.infrastructure.event.WorkflowTaskDispatchEvent;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.StepCall;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import io.workflow.domain.participant.receipt.WorkflowStepReceipt;
import io.workflow.domain.participant.receipt.WorkflowStepReceiptRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkflowStepDispatchListenerTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-07T00:00:00Z"), ZoneOffset.UTC);

    private static final WorkflowStepDescriptor<String, String, Void> OP_A =
            WorkflowStepDescriptor.assertion("module.op-a", String.class, String.class);

    private static final WorkflowStepDescriptor<String, String, Void> OP_B =
            WorkflowStepDescriptor.assertion("module.op-b", String.class, String.class);

    @Mock
    private PlatformTransactionManager transactionManager;

    @Mock
    private WorkflowStepReceiptRepository receiptRepository;

    @Mock
    private DomainEventProducer domainEventProducer;

    @Mock
    private WorkflowStepHandler<String, String> handlerA;

    @Mock
    private WorkflowStepHandler<String, String> handlerB;

    @Test
    void onTaskDispatch_registeredAndForeignOperations_routesToOwningExecutorOnly() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenAnswer(invocation -> new SimpleTransactionStatus());
        doReturn(OP_A).when(handlerA).descriptor();
        doReturn(OP_B).when(handlerB).descriptor();
        when(handlerB.invoke(eq("hello"), any(StepCall.class))).thenReturn("hello");
        when(receiptRepository.findByLogicalOperationId("op-module.op-b")).thenReturn(Optional.empty());
        when(receiptRepository.saveIfAbsent(any(WorkflowStepReceipt.class))).thenReturn(true);

        WorkflowStepDispatchExecutor executorA = executor("mod-a", handlerA);
        WorkflowStepDispatchExecutor executorB = executor("mod-b", handlerB);
        WorkflowStepDispatchListener listener = new WorkflowStepDispatchListener(List.of(executorA, executorB));

        listener.onTaskDispatch(event("module.op-b"));
        listener.onTaskDispatch(event("module.unknown"));

        verify(handlerA, never()).invoke(any(), any());
        verify(handlerB, times(1)).invoke(eq("hello"), any(StepCall.class));
    }

    @Test
    void constructor_duplicateOperationAcrossExecutors_throwsIllegalArgument() {
        doReturn(OP_A).when(handlerA).descriptor();
        doReturn(OP_A).when(handlerB).descriptor();

        WorkflowStepDispatchExecutor first = executor("mod-a", handlerA);
        WorkflowStepDispatchExecutor duplicate = executor("mod-b", handlerB);

        assertThrows(
                IllegalArgumentException.class,
                () -> new WorkflowStepDispatchListener(List.of(first, duplicate))
        );
    }

    private WorkflowStepDispatchExecutor executor(String module, WorkflowStepHandler<String, String> handler) {
        return new WorkflowStepDispatchExecutor(
                module,
                List.of(handler),
                transactionManager,
                receiptRepository,
                domainEventProducer,
                new JacksonWorkflowPayloadCodec(),
                CLOCK
        );
    }

    private static WorkflowTaskDispatchEvent event(String operation) {
        return new WorkflowTaskDispatchEvent(
                "merchant-1",
                "sample-wf",
                1,
                1,
                "exec-1",
                "node-1",
                operation,
                "op-" + operation,
                "att-1",
                1,
                WorkflowPhase.FORWARD,
                "\"hello\""
        );
    }
}
