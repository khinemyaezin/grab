package io.workflow.domain.runtime.spi.timer;

import io.workflow.domain.core.validation.WorkflowPreconditions;
import io.workflow.domain.engine.message.WorkflowTimer;

import java.time.Instant;
import java.util.Objects;

public record WorkflowTimerClaim(
        String timerId,
        String executionId,
        WorkflowTimer timer,
        String leaseOwner,
        Instant leaseUntil
) {

    public WorkflowTimerClaim {
        timerId = WorkflowPreconditions.requireNonBlank(timerId, "timerId");
        executionId = WorkflowPreconditions.requireNonBlank(executionId, "executionId");
        timer = Objects.requireNonNull(timer, "timer");
        leaseOwner = WorkflowPreconditions.requireNonBlank(leaseOwner, "leaseOwner");
        leaseUntil = Objects.requireNonNull(leaseUntil, "leaseUntil");
    }
}
