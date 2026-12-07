package io.workflow.domain.runtime.registry;

import io.workflow.domain.core.identity.WorkflowDefinitionKey;
import io.workflow.domain.definition.model.WorkflowDefinition;

import java.util.Map;
import java.util.Optional;

public interface WorkflowDefinitionCatalog {

    Optional<WorkflowDefinition<?, ?>> find(String name, int version);

    WorkflowDefinition<?, ?> require(String name, int version);

    Map<WorkflowDefinitionKey, WorkflowDefinition<?, ?>> definitions();
}
