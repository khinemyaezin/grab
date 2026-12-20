package io.workflow.domain.runtime.spi.timer;

import io.workflow.domain.engine.message.WorkflowTimerIntent;

import java.util.List;

@FunctionalInterface
public interface WorkflowTimerScheduler {

    void schedule(String executionId, List<WorkflowTimerIntent> timers);
}
