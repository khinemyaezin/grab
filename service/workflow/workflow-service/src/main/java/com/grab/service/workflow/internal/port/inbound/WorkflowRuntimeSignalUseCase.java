package com.grab.service.workflow.internal.port.inbound;

import com.grab.service.workflow.internal.model.SignalMessage;
import com.grab.service.workflow.internal.model.SignalResult;

public interface WorkflowRuntimeSignalUseCase {

    SignalResult accept(SignalMessage message);
}
