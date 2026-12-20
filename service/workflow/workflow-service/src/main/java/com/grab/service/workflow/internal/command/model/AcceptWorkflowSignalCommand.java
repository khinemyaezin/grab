package com.grab.service.workflow.internal.command.model;

import com.grab.framework.cqrs.command.Command;
import com.grab.service.workflow.internal.model.SignalMessage;
import com.grab.service.workflow.internal.model.SignalResult;

public record AcceptWorkflowSignalCommand(
        SignalMessage message
) implements Command<SignalResult> {
}
