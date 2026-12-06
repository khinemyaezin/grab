package io.workflow.domain.definition.model;

import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.util.Objects;

public record StepRef<T>(String nodeId, Class<T> outputType) {

    public StepRef {
        nodeId = WorkflowPreconditions.requireNonBlank(nodeId, "nodeId");
        outputType = Objects.requireNonNull(outputType, "outputType");
    }
}
