package io.workflow.domain.runtime.port;

import java.time.Instant;

public interface WorkflowExecutionStarter {

    RuntimeStartResult start(StartWorkflowCommand command, Instant now);
}
