package com.grab.service.workflow.internal.port.inbound;

import com.grab.service.workflow.internal.model.StartMessage;
import com.grab.service.workflow.internal.model.StartResult;

public interface StartWorkflowUseCase {

    StartResult execute(StartMessage message);
}
