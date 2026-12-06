package io.workflow.domain.runtime.port;

import io.workflow.domain.engine.message.WorkflowSignal;

import java.time.Instant;

public interface WorkflowSignalIngress {

    RuntimeSignalResult accept(String callerScope, WorkflowSignal signal, Instant now);
}
