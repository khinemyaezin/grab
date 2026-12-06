package io.workflow.domain.runtime.spi.persistence;

import io.workflow.domain.core.validation.WorkflowPreconditions;
import io.workflow.domain.engine.state.WorkflowExecutionState;

import java.time.Instant;
import java.util.Objects;

public record WorkflowStoredExecution(
        String callerScope,
        int payloadVersion,
        String idempotencyKey,
        WorkflowExecutionState state,
        Instant createdAt,
        Instant updatedAt,
        long version
) {

    public WorkflowStoredExecution {
        callerScope = WorkflowPreconditions.requireNonBlank(callerScope, "callerScope");
        payloadVersion = WorkflowPreconditions.requirePositive(payloadVersion, "payloadVersion");
        idempotencyKey = WorkflowPreconditions.requireNonBlank(idempotencyKey, "idempotencyKey");
        state = Objects.requireNonNull(state, "state");
        createdAt = Objects.requireNonNull(createdAt, "createdAt");
        updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
        version = WorkflowPreconditions.requireNonNegative(version, "version");
    }
}
