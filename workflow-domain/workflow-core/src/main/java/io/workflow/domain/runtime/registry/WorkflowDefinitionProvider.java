package io.workflow.domain.runtime.registry;

import io.workflow.domain.core.identity.Workflow;
import io.workflow.domain.definition.model.WorkflowDefinition;

public interface WorkflowDefinitionProvider<I, O> {

    Workflow identity();

    WorkflowDefinition<I, O> definition();

    void validateStart(String callerScope, I input);
}
