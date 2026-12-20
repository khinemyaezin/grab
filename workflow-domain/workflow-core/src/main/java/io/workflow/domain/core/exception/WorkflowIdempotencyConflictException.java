package io.workflow.domain.core.exception;

public final class WorkflowIdempotencyConflictException extends WorkflowException {

    public WorkflowIdempotencyConflictException(String message) {
        super(message);
    }
}
