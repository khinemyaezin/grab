package com.grab.service.workflow.internal.port.inbound;

import io.workflow.domain.runtime.spi.timer.WorkflowTimerClaim;

import java.util.Optional;

public interface WorkflowTimerProcessingPort {

    Optional<WorkflowTimerClaim> claim();

    void process(WorkflowTimerClaim claim);
}
