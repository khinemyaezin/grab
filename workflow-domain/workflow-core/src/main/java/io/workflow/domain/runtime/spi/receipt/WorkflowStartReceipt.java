package io.workflow.domain.runtime.spi.receipt;

import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.time.Instant;
import java.util.Objects;

public record WorkflowStartReceipt(
        String callerScope,
        String idempotencyKey,
        String definitionName,
        int definitionVersion,
        String executionId,
        Instant createdAt
) {

    public WorkflowStartReceipt {
        callerScope = WorkflowPreconditions.requireNonBlank(callerScope, "callerScope");
        idempotencyKey = WorkflowPreconditions.requireNonBlank(idempotencyKey, "idempotencyKey");
        definitionName = WorkflowPreconditions.requireNonBlank(definitionName, "definitionName");
        definitionVersion = WorkflowPreconditions.requirePositive(definitionVersion, "definitionVersion");
        executionId = WorkflowPreconditions.requireNonBlank(executionId, "executionId");
        createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }
}
