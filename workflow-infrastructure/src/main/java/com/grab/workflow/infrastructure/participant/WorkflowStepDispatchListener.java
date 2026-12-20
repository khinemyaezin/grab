package com.grab.workflow.infrastructure.participant;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.workflow.infrastructure.event.WorkflowTaskDispatchEvent;
import org.springframework.context.event.EventListener;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class WorkflowStepDispatchListener {

    private static final Logger log = Loggers.getLogger(WorkflowStepDispatchListener.class);

    private final List<WorkflowStepDispatchExecutor> executors;

    public WorkflowStepDispatchListener(List<WorkflowStepDispatchExecutor> executors) {
        Objects.requireNonNull(executors, "executors");
        validateDisjointOwnership(executors);
        this.executors = List.copyOf(executors);
    }

    @EventListener
    public void onTaskDispatch(WorkflowTaskDispatchEvent event) {
        Objects.requireNonNull(event, "event");
        for (WorkflowStepDispatchExecutor executor : executors) {
            boolean handled = executor.handle(event);
            if (handled) {
                log.debug(
                        "Routed workflow task dispatch executionId={} op={} phase={} module={}",
                        event.executionId(),
                        event.operation(),
                        event.phase(),
                        executor.moduleName()
                );
                return;
            }
        }
    }

    private static void validateDisjointOwnership(List<WorkflowStepDispatchExecutor> executors) {
        Set<String> seenForward = new HashSet<>();
        Set<String> seenCompensation = new HashSet<>();
        for (WorkflowStepDispatchExecutor executor : executors) {
            Objects.requireNonNull(executor, "executor");
            Set<String> forwardOps = executor.forwardOperations();
            for (String op : forwardOps) {
                boolean added = seenForward.add(op);
                if (!added) {
                    throw new IllegalArgumentException(
                            "Multiple workflow executors claim forward operation " + op
                    );
                }
            }
            Set<String> compOps = executor.compensationOperations();
            for (String op : compOps) {
                boolean added = seenCompensation.add(op);
                if (!added) {
                    throw new IllegalArgumentException(
                            "Multiple workflow executors claim compensation operation " + op
                    );
                }
            }
        }
    }
}
