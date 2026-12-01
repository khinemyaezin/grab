package com.grab.service.workflow.internal.port.inbound;

import com.grab.service.workflow.internal.model.OperationResult;
import com.grab.service.workflow.internal.model.RetryIncidentMessage;

public interface RetryWorkflowIncidentUseCase {

    OperationResult execute(RetryIncidentMessage message);
}
