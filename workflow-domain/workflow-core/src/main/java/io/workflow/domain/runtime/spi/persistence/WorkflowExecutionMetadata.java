package io.workflow.domain.runtime.spi.persistence;

import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.time.Instant;
import java.util.Objects;

public record WorkflowExecutionMetadata(
        String executionId,
        String definitionName,
        int definitionVersion,
        int payloadVersion,
        String callerScope,
        ExecutionStatus status,
        Instant createdAt,
        Instant updatedAt,
        String resultJson,
        String errorMessage,
        String failureReason
) {

    public WorkflowExecutionMetadata(
            String executionId,
            String definitionName,
            int definitionVersion,
            int payloadVersion,
            String callerScope,
            ExecutionStatus status,
            Instant createdAt,
            Instant updatedAt
    ) {
        this(
                executionId,
                definitionName,
                definitionVersion,
                payloadVersion,
                callerScope,
                status,
                createdAt,
                updatedAt,
                null,
                null,
                null
        );
    }

    public WorkflowExecutionMetadata {
        executionId = WorkflowPreconditions.requireNonBlank(executionId, "executionId");
        definitionName = WorkflowPreconditions.requireNonBlank(definitionName, "definitionName");
        definitionVersion = WorkflowPreconditions.requirePositive(definitionVersion, "definitionVersion");
        payloadVersion = WorkflowPreconditions.requirePositive(payloadVersion, "payloadVersion");
        callerScope = WorkflowPreconditions.requireNonBlank(callerScope, "callerScope");
        status = Objects.requireNonNull(status, "status");
        createdAt = Objects.requireNonNull(createdAt, "createdAt");
        updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
