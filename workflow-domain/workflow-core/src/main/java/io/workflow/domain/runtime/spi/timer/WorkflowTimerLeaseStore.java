package io.workflow.domain.runtime.spi.timer;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

public interface WorkflowTimerLeaseStore {

    List<WorkflowTimerClaim> claimDue(Instant now, int limit, Duration lease);

    boolean isCurrent(WorkflowTimerClaim claim, Instant now);

    void markFired(WorkflowTimerClaim claim);
}
