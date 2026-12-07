package com.grab.service.workflow.internal.adapter.inbound.scheduling;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import io.workflow.domain.runtime.spi.timer.WorkflowTimerClaim;
import com.grab.scheduling.infrastructure.CompetingWorkerJob;
import com.grab.service.workflow.internal.command.model.ClaimDueWorkflowTimerCommand;
import com.grab.service.workflow.internal.command.model.ProcessWorkflowTimerCommand;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

@Component
@ConditionalOnProperty(name = "workflow.workers-enabled", havingValue = "true")
public class WorkflowTimerWorker {

    private static final Logger log = Loggers.getLogger(WorkflowTimerWorker.class);
    private static final int MAX_TIMERS_PER_POLL = 32;

    private final CommandBus commandBus;

    public WorkflowTimerWorker(@Qualifier("workflowCommandBus") CommandBus commandBus) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus");
    }

    @CompetingWorkerJob("Workflow timers are claimed row-by-row with pessimistic lease locks")
    @Scheduled(fixedDelayString = "${workflow.timer.fixed-delay-ms:1000}")
    public void poll() {
        for (int index = 0; index < MAX_TIMERS_PER_POLL; index++) {
            ClaimDueWorkflowTimerCommand claimCommand = new ClaimDueWorkflowTimerCommand();
            Optional<WorkflowTimerClaim> claim = commandBus.dispatch(claimCommand);
            if (claim.isEmpty()) {
                return;
            }
            WorkflowTimerClaim timer = claim.orElseThrow();
            try {
                ProcessWorkflowTimerCommand processCommand = new ProcessWorkflowTimerCommand(timer);
                commandBus.dispatch(processCommand);
            } catch (RuntimeException exception) {
                log.error("Workflow timer transition failed for {}", timer.executionId(), exception);
            }
        }
    }
}
