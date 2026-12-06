package com.grab.service.workflow.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import io.workflow.domain.runtime.spi.timer.WorkflowTimerClaim;
import com.grab.service.workflow.internal.command.model.ClaimDueWorkflowTimerCommand;
import com.grab.service.workflow.internal.config.WorkflowTransactional;
import com.grab.service.workflow.internal.port.inbound.WorkflowTimerProcessingPort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

import java.util.Optional;

@Component
public class ClaimDueWorkflowTimerCommandHandler
        implements CommandHandler<ClaimDueWorkflowTimerCommand, Optional<WorkflowTimerClaim>> {

    private final WorkflowTimerProcessingPort service;

    public ClaimDueWorkflowTimerCommandHandler(WorkflowTimerProcessingPort service) {
        this.service = service;
    }

    @Override
    @WorkflowTransactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<WorkflowTimerClaim> handle(ClaimDueWorkflowTimerCommand command) {
        return service.claim();
    }

    @Override
    public Class<ClaimDueWorkflowTimerCommand> getCommandType() {
        return ClaimDueWorkflowTimerCommand.class;
    }
}
