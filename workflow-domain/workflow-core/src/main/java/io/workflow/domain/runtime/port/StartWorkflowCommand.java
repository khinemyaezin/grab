package io.workflow.domain.runtime.port;

import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.util.Objects;

public record StartWorkflowCommand(
        String definitionName,
        int definitionVersion,
        int payloadVersion,
        String callerScope,
        String idempotencyKey,
        Object input,
        String executionId
) {

    public StartWorkflowCommand {
        definitionName = WorkflowPreconditions.requireNonBlank(definitionName, "definitionName");
        definitionVersion = WorkflowPreconditions.requirePositive(definitionVersion, "definitionVersion");
        payloadVersion = WorkflowPreconditions.requirePositive(payloadVersion, "payloadVersion");
        callerScope = WorkflowPreconditions.requireNonBlank(callerScope, "callerScope");
        idempotencyKey = WorkflowPreconditions.requireNonBlank(idempotencyKey, "idempotencyKey");
        input = Objects.requireNonNull(input, "input");
        executionId = WorkflowPreconditions.requireNonBlank(executionId, "executionId");
    }
}
