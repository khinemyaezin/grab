package io.workflow.domain.core.exception;

public abstract sealed class WorkflowException extends RuntimeException permits
        WorkflowDefinitionException,
        WorkflowCorrelationException,
        WorkflowIdempotencyConflictException,
        WorkflowConcurrencyException,
        WorkflowReceiptConflictException,
        WorkflowMappingException,
        WorkflowAuthorizationException {

    protected WorkflowException(String message) {
        super(message);
    }

    protected WorkflowException(String message, Throwable cause) {
        super(message, cause);
    }
}
