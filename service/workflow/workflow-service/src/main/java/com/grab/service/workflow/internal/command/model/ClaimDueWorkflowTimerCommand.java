package com.grab.service.workflow.internal.command.model;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.workflow.WorkflowTimerClaim;

import java.util.Optional;

public record ClaimDueWorkflowTimerCommand() implements Command<Optional<WorkflowTimerClaim>> {
}
