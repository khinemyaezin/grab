package io.workflow.domain.core.status;

public enum ExecutionStatus {
    RUNNING,
    WAITING,
    COMPENSATING,
    COMPLETED,
    FAILED,
    COMPENSATED,
    NEEDS_ATTENTION;

    public boolean isTerminal() {
        return this == COMPLETED
                || this == COMPENSATED
                || this == FAILED
                || this == NEEDS_ATTENTION;
    }
}
