package io.workflow.domain.runtime.registry;

import io.workflow.domain.definition.model.WorkflowDefinition;

public interface WorkflowDefinitionRegistrar {

    void register(WorkflowDefinition<?, ?> definition);

    void register(WorkflowDefinitionProvider<?, ?> provider);
}
