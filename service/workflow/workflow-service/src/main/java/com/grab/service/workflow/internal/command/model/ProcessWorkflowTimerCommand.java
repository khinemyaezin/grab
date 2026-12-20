package com.grab.service.workflow.internal.command.model;

import com.grab.framework.cqrs.command.Command;
import io.workflow.domain.runtime.spi.timer.WorkflowTimerClaim;

import java.util.Objects;

public record ProcessWorkflowTimerCommand(WorkflowTimerClaim claim) implements Command<Void> {

    public ProcessWorkflowTimerCommand {
        Objects.requireNonNull(claim, "claim");
    }
}
