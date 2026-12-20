package io.workflow.domain.core.status;

public enum NodeExecutionStatus {
    PENDING,
    ACTIVE,
    DISPATCHED,
    RETRY_WAIT,
    SUCCEEDED,
    FAILED,
    SKIPPED,
    UNKNOWN,
    COMPENSATING,
    COMPENSATED;

    public boolean isTerminal() {
        return this == SUCCEEDED
                || this == SKIPPED
                || this == FAILED
                || this == UNKNOWN
                || this == COMPENSATED;
    }
}
