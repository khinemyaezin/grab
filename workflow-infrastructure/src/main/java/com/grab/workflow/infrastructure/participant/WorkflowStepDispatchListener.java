package com.grab.workflow.infrastructure.participant;

import com.grab.workflow.infrastructure.event.WorkflowTaskDispatchEvent;
import org.springframework.context.event.EventListener;

import java.util.List;
import java.util.Objects;

public final class WorkflowStepDispatchListener {

    private final List<WorkflowStepDispatchExecutor> executors;

    public WorkflowStepDispatchListener(List<WorkflowStepDispatchExecutor> executors) {
        Objects.requireNonNull(executors, "executors");
        this.executors = List.copyOf(executors);
    }

    @EventListener
    public void onTaskDispatch(WorkflowTaskDispatchEvent event) {
        for (WorkflowStepDispatchExecutor executor : executors) {
            if (executor.handle(event)) {
                return;
            }
        }
    }
}
