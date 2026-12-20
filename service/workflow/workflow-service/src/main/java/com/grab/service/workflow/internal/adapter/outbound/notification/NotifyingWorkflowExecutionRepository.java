package com.grab.service.workflow.internal.adapter.outbound.notification;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionRepository;
import io.workflow.domain.runtime.spi.persistence.WorkflowStoredExecution;
import org.springframework.context.ApplicationEventPublisher;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class NotifyingWorkflowExecutionRepository implements WorkflowExecutionRepository {

    private static final Logger log = Loggers.getLogger(NotifyingWorkflowExecutionRepository.class);

    private final WorkflowExecutionRepository delegate;
    private final ApplicationEventPublisher eventPublisher;
    private final Map<String, WorkflowTerminalNotificationMapper<?>> mappersByWorkflowName;

    public NotifyingWorkflowExecutionRepository(
            WorkflowExecutionRepository delegate,
            ApplicationEventPublisher eventPublisher,
            List<WorkflowTerminalNotificationMapper<?>> mappers
    ) {
        this.delegate = Objects.requireNonNull(delegate, "delegate is required");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher is required");
        Objects.requireNonNull(mappers, "mappers is required");
        this.mappersByWorkflowName = indexMappers(mappers);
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
        String workflowName = state.workflowName();
        String executionId = state.executionId();
        WorkflowTerminalNotificationMapper<?> mapper = mappersByWorkflowName.get(workflowName);
        if (mapper == null) {
            log.warn(
                    "No terminal notification mapper registered for workflowName={} executionId={}",
                    workflowName,
                    executionId
            );
            return;
        }
        Optional<WorkflowTerminalDetails> mappedDetails = mapper.fromState(state);
        WorkflowTerminalDetails details = mappedDetails.orElse(null);
        if (details == null) {
            return;
        }
        String recipientId = details.recipientId();
        if (recipientId == null || recipientId.isBlank()) {
            return;
        }
        String scopeId = saved.callerScope();
        String idempotencyKey = saved.idempotencyKey();
        String failureReason = state.failureReason();
        boolean partiallyApplied = details.partiallyApplied();
        WorkflowTerminalTransitionEvent event = new WorkflowTerminalTransitionEvent(
                executionId,
                workflowName,
                status,
                recipientId,
                scopeId,
                idempotencyKey,
                failureReason,
                partiallyApplied
        );
        eventPublisher.publishEvent(event);
    }

    private static Map<String, WorkflowTerminalNotificationMapper<?>> indexMappers(
            List<WorkflowTerminalNotificationMapper<?>> mappers
    ) {
        Map<String, WorkflowTerminalNotificationMapper<?>> indexed = new LinkedHashMap<>();
        for (WorkflowTerminalNotificationMapper<?> mapper : mappers) {
            Objects.requireNonNull(mapper, "mapper must not be null");
            String workflowName = mapper.workflowName();
            if (workflowName == null || workflowName.isBlank()) {
                throw new IllegalArgumentException("WorkflowTerminalNotificationMapper workflowName must not be blank");
            }
            WorkflowTerminalNotificationMapper<?> previous = indexed.put(workflowName, mapper);
            if (previous != null) {
                throw new IllegalStateException(
                        "Duplicate WorkflowTerminalNotificationMapper registered for workflowName: " + workflowName
                );
            }
        }
        return Map.copyOf(indexed);
    }
}
