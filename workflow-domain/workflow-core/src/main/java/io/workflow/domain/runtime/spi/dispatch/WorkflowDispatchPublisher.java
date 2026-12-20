package io.workflow.domain.runtime.spi.dispatch;

import io.workflow.domain.engine.message.WorkflowDispatch;

import java.util.List;

@FunctionalInterface
public interface WorkflowDispatchPublisher {

    void publish(String executionId, List<WorkflowDispatch> dispatches);
}
