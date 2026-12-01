package com.grab.service.workflow.internal.command.model;

import com.grab.framework.cqrs.command.Command;
import com.grab.service.workflow.internal.model.CancelMessage;
import com.grab.service.workflow.internal.model.OperationResult;

public record CancelWorkflowRuntimeCommand(
        CancelMessage message
) implements Command<OperationResult> {
}
