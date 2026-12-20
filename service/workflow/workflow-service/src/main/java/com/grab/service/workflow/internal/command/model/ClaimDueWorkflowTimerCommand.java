package com.grab.service.workflow.internal.command.model;

import com.grab.framework.cqrs.command.Command;
import io.workflow.domain.runtime.spi.timer.WorkflowTimerClaim;

import java.util.Optional;

public record ClaimDueWorkflowTimerCommand() implements Command<Optional<WorkflowTimerClaim>> {
}
