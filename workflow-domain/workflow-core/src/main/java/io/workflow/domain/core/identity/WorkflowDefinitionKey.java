package io.workflow.domain.core.identity;

import io.workflow.domain.core.validation.WorkflowPreconditions;

public record WorkflowDefinitionKey(String name, int version) {

    public WorkflowDefinitionKey {
        name = WorkflowPreconditions.requireNonBlank(name, "name");
        version = WorkflowPreconditions.requirePositive(version, "version");
    }
}
