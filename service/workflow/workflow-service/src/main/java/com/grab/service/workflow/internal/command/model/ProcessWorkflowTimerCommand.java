package com.grab.service.workflow.internal.command.model;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.workflow.WorkflowTimerClaim;

import java.util.Objects;

public record ProcessWorkflowTimerCommand(WorkflowTimerClaim claim) implements Command<Void> {

    public ProcessWorkflowTimerCommand {
        Objects.requireNonNull(claim, "claim");
    }
}
