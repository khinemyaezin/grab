package com.grab.service.workflow.internal.port.inbound;

import com.grab.service.workflow.internal.model.CancelMessage;
import com.grab.service.workflow.internal.model.OperationResult;

public interface CancelWorkflowUseCase {

    OperationResult execute(CancelMessage message);
}
