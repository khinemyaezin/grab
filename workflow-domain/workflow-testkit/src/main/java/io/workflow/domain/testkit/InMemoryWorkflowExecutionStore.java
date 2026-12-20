package io.workflow.domain.testkit;

import io.workflow.domain.core.exception.WorkflowConcurrencyException;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionMetadata;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionMetadataReader;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionRepository;
import io.workflow.domain.runtime.spi.persistence.WorkflowStoredExecution;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class InMemoryWorkflowExecutionStore implements
        WorkflowExecutionRepository,
        WorkflowExecutionMetadataReader {

    private final Map<String, WorkflowStoredExecution> executions = new LinkedHashMap<>();

    @Override
    public WorkflowStoredExecution create(WorkflowStoredExecution execution) {
        String id = execution.state().executionId();
        if (executions.containsKey(id)) {
            throw new WorkflowConcurrencyException(id, null);
        }
        WorkflowStoredExecution stored = new WorkflowStoredExecution(
                execution.callerScope(),
                execution.payloadVersion(),
                execution.idempotencyKey(),
                execution.state(),
                execution.createdAt(),
                execution.updatedAt(),
                1L
        );
        executions.put(id, stored);
        return stored;
    }

    @Override
    public WorkflowStoredExecution save(WorkflowStoredExecution execution) {
        String id = execution.state().executionId();
        WorkflowStoredExecution existing = executions.get(id);
        if (existing == null || existing.version() != execution.version()) {
            throw new WorkflowConcurrencyException(id, null);
        }
        WorkflowStoredExecution stored = new WorkflowStoredExecution(
                execution.callerScope(),
                execution.payloadVersion(),
                execution.idempotencyKey(),
                execution.state(),
                execution.createdAt(),
                execution.updatedAt(),
                existing.version() + 1L
        );
        executions.put(id, stored);
        return stored;
    }

    @Override
    public Optional<WorkflowStoredExecution> find(String executionId, WorkflowDefinition<?, ?> definition) {
        return Optional.ofNullable(executions.get(executionId));
    }

    @Override
    public Optional<WorkflowExecutionMetadata> findMetadata(String executionId) {
        WorkflowStoredExecution stored = executions.get(executionId);
        if (stored == null) {
            return Optional.empty();
        }
        WorkflowExecutionState state = stored.state();
        return Optional.of(new WorkflowExecutionMetadata(
                state.executionId(),
                state.workflowName(),
                state.definitionVersion(),
                stored.payloadVersion(),
                stored.callerScope(),
                state.status(),
                stored.createdAt(),
                stored.updatedAt(),
                null,
                state.failureReason(),
                state.failureReason()
        ));
    }
}
