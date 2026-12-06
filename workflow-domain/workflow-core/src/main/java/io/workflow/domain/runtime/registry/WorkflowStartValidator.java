package io.workflow.domain.runtime.registry;

import io.workflow.domain.definition.model.WorkflowDefinition;

@FunctionalInterface
public interface WorkflowStartValidator {

    void validateStart(WorkflowDefinition<?, ?> definition, String callerScope, Object input);
}
