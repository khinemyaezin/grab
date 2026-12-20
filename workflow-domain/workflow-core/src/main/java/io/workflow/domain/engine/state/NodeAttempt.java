package io.workflow.domain.engine.state;

import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.time.Instant;

public record NodeAttempt(
        String logicalOperationId,
        String id,
        int number,
        Instant deadline,
        Instant retryAt,
        int generation
) {

    public NodeAttempt {
        number = WorkflowPreconditions.requireNonNegative(number, "number");
        generation = WorkflowPreconditions.requireNonNegative(generation, "generation");
    }

    public static NodeAttempt initial() {
        return new NodeAttempt(null, null, 0, null, null, 0);
    }

    public NodeAttempt dispatch(String operationId, String nextId, Instant dueAt) {
        return new NodeAttempt(operationId, nextId, number + 1, dueAt, null, generation + 1);
    }

    public NodeAttempt scheduleRetry(Instant dueAt) {
        return new NodeAttempt(logicalOperationId, id, number, deadline, dueAt, generation + 1);
    }

    public NodeAttempt clearRetry() {
        return new NodeAttempt(logicalOperationId, id, number, deadline, null, generation);
    }
}
