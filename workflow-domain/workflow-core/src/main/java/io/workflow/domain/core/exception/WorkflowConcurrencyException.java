package io.workflow.domain.core.exception;

public final class WorkflowConcurrencyException extends WorkflowException {

    public WorkflowConcurrencyException(String executionId, Throwable cause) {
        super("Concurrent workflow update: " + executionId, cause);
    }
}
