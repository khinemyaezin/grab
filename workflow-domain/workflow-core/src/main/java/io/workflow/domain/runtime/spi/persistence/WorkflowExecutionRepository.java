package io.workflow.domain.runtime.spi.persistence;

import io.workflow.domain.definition.model.WorkflowDefinition;

import java.util.Optional;

public interface WorkflowExecutionRepository {

    WorkflowStoredExecution create(WorkflowStoredExecution execution);

    WorkflowStoredExecution save(WorkflowStoredExecution execution);

    Optional<WorkflowStoredExecution> find(String executionId, WorkflowDefinition<?, ?> definition);
}
