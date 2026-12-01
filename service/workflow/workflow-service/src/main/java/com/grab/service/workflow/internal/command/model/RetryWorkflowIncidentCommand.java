package com.grab.service.workflow.internal.command.model;

import com.grab.framework.cqrs.command.Command;
import com.grab.service.workflow.internal.model.OperationResult;
import com.grab.service.workflow.internal.model.RetryIncidentMessage;

public record RetryWorkflowIncidentCommand(
        RetryIncidentMessage message
) implements Command<OperationResult> {
}
