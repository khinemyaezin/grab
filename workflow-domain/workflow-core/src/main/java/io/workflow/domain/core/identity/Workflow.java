package io.workflow.domain.core.identity;

import io.workflow.domain.core.validation.WorkflowPreconditions;

public record Workflow(String name, int definitionVersion, int payloadVersion) {

    public Workflow {
        name = WorkflowPreconditions.requireNonBlank(name, "name");
        definitionVersion = WorkflowPreconditions.requirePositive(definitionVersion, "definitionVersion");
        payloadVersion = WorkflowPreconditions.requirePositive(payloadVersion, "payloadVersion");
    }

    public WorkflowDefinitionKey definitionKey() {
        return new WorkflowDefinitionKey(name, definitionVersion);
    }
}
