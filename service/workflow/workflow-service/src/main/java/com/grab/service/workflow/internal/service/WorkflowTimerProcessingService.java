package com.grab.service.workflow.internal.service;

import com.grab.service.workflow.internal.port.inbound.WorkflowTimerProcessingPort;
import io.workflow.domain.runtime.port.WorkflowTimerProcessor;
import io.workflow.domain.runtime.spi.timer.WorkflowTimerClaim;
import io.workflow.domain.runtime.spi.timer.WorkflowTimerLeaseStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

@Service
public class WorkflowTimerProcessingService implements WorkflowTimerProcessingPort {

    private final WorkflowTimerLeaseStore timerLeaseStore;
    private final WorkflowTimerProcessor timerProcessor;
    private final Clock clock;
    private final Duration lease;

    public WorkflowTimerProcessingService(
            WorkflowTimerLeaseStore timerLeaseStore,
            WorkflowTimerProcessor timerProcessor,
            @Qualifier("workflowClock") Clock clock,
            @Value("${workflow.timer.lease:PT60S}") String leaseSetting
    ) {
        this.clock = Objects.requireNonNull(clock, "clock");
        Duration parsedLease = Duration.parse(leaseSetting);
        if (parsedLease.isNegative() || parsedLease.isZero()) {
            throw new IllegalArgumentException("Workflow timer lease must be positive");
        }
        this.lease = parsedLease;
        this.timerLeaseStore = Objects.requireNonNull(timerLeaseStore, "timerLeaseStore");
        this.timerProcessor = Objects.requireNonNull(timerProcessor, "timerProcessor");
    }

    @Override
    public Optional<WorkflowTimerClaim> claim() {
        Instant now = clock.instant();
        return timerLeaseStore.claimDue(now, 1, lease).stream().findFirst();
    }

    @Override
    public void process(WorkflowTimerClaim claim) {
        Objects.requireNonNull(claim, "claim");
        Instant processingTime = clock.instant();
        if (!timerLeaseStore.isCurrent(claim, processingTime)) {
            return;
        }
        if (!processingTime.isBefore(claim.leaseUntil())) {
            return;
        }
        timerProcessor.onTimer(claim, processingTime);
        timerLeaseStore.markFired(claim);
    }
}
