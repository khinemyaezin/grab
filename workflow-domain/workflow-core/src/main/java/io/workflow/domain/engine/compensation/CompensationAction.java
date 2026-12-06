package io.workflow.domain.engine.compensation;

import io.workflow.domain.core.retry.RetryPolicy;
import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.time.Duration;
import java.util.Objects;

public record CompensationAction(
        String nodeId,
        String operation,
        Duration timeout,
        RetryPolicy retryPolicy
) {

    public CompensationAction {
        nodeId = WorkflowPreconditions.requireNonBlank(nodeId, "nodeId");
        operation = WorkflowPreconditions.requireNonBlank(operation, "operation");
        timeout = WorkflowPreconditions.requirePositive(timeout, "timeout");
        retryPolicy = Objects.requireNonNull(retryPolicy, "retryPolicy");
    }
}
