package com.grab.service.workflow.internal.command.model;

import com.grab.framework.cqrs.command.Command;
import com.grab.service.workflow.internal.model.StartMessage;
import com.grab.service.workflow.internal.model.StartResult;

public record StartWorkflowRuntimeCommand(
        StartMessage message
) implements Command<StartResult> {
}
