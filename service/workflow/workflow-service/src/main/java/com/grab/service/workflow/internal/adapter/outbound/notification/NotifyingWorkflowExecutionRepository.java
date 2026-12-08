package com.grab.service.workflow.internal.adapter.outbound.notification;

import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductInput;
import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionRepository;
import io.workflow.domain.runtime.spi.persistence.WorkflowStoredExecution;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Objects;
import java.util.Optional;

public final class NotifyingWorkflowExecutionRepository implements WorkflowExecutionRepository {

    private final WorkflowExecutionRepository delegate;
    private final ApplicationEventPublisher eventPublisher;

    public NotifyingWorkflowExecutionRepository(
            WorkflowExecutionRepository delegate,
            ApplicationEventPublisher eventPublisher
    ) {
        this.delegate = Objects.requireNonNull(delegate, "delegate is required");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher is required");
    }

    @Override
    public WorkflowStoredExecution create(WorkflowStoredExecution storedExecution) {
        WorkflowStoredExecution saved = delegate.create(storedExecution);
        publishIfTerminal(saved);
        return saved;
    }

    @Override
    public WorkflowStoredExecution save(WorkflowStoredExecution storedExecution) {
        WorkflowStoredExecution saved = delegate.save(storedExecution);
        publishIfTerminal(saved);
        return saved;
    }

    @Override
    public Optional<WorkflowStoredExecution> find(String executionId, WorkflowDefinition<?, ?> definition) {
        return delegate.find(executionId, definition);
    }

    private void publishIfTerminal(WorkflowStoredExecution saved) {
        WorkflowExecutionState state = saved.state();
        ExecutionStatus status = state.status();
        if (!status.isTerminal()) {
            return;
        }
        String recipientId = resolveRecipientId(state);
        if (recipientId == null || recipientId.isBlank()) {
            return;
        }
        String scopeId = saved.callerScope();
        String executionId = state.executionId();
        String workflowName = state.workflowName();
        String idempotencyKey = saved.idempotencyKey();
        String errorMessage = state.failureReason();
        boolean partiallyApplied = status == ExecutionStatus.FAILED || status == ExecutionStatus.NEEDS_ATTENTION;

        WorkflowTerminalTransitionEvent event = new WorkflowTerminalTransitionEvent(
                executionId,
                workflowName,
                status,
                recipientId,
                scopeId,
                idempotencyKey,
                errorMessage,
                partiallyApplied
        );
        eventPublisher.publishEvent(event);
    }

    private String resolveRecipientId(WorkflowExecutionState state) {
        Object input = state.input();
        if (input instanceof CreateSellableProductInput sellableProductInput) {
            return sellableProductInput.actorId();
        }
        return null;
    }
}
