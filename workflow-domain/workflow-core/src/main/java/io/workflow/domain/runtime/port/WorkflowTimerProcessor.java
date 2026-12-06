package io.workflow.domain.runtime.port;

import io.workflow.domain.runtime.spi.timer.WorkflowTimerClaim;

import java.time.Instant;

public interface WorkflowTimerProcessor {

    RuntimeOperationResult onTimer(WorkflowTimerClaim claim, Instant now);
}
