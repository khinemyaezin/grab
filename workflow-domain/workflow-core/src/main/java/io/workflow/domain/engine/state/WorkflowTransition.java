package io.workflow.domain.engine.state;

import io.workflow.domain.core.status.SignalDisposition;
import io.workflow.domain.engine.message.WorkflowDispatch;
import io.workflow.domain.engine.message.WorkflowTimerIntent;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record WorkflowTransition(
        WorkflowExecutionState state,
        List<WorkflowDispatch> dispatches,
        List<WorkflowTimerIntent> timers,
        SignalDisposition signalDisposition
) {

    public WorkflowTransition {
        state = Objects.requireNonNull(state, "state");
        dispatches = List.copyOf(Objects.requireNonNull(dispatches, "dispatches"));
        timers = List.copyOf(Objects.requireNonNull(timers, "timers"));
        signalDisposition = Objects.requireNonNull(signalDisposition, "signalDisposition");
    }

    public static WorkflowTransition unchanged(WorkflowExecutionState state, SignalDisposition disposition) {
        return new WorkflowTransition(state, List.of(), List.of(), disposition);
    }

    public WorkflowTransition withAdditionalTimer(WorkflowTimerIntent timer) {
        Objects.requireNonNull(timer, "timer");
        List<WorkflowTimerIntent> combined = new ArrayList<>(timers);
        combined.add(timer);
        return new WorkflowTransition(state, dispatches, combined, signalDisposition);
    }
}
