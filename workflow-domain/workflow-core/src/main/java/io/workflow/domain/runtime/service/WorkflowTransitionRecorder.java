package io.workflow.domain.runtime.service;

import io.workflow.domain.engine.state.WorkflowTransition;
import io.workflow.domain.runtime.spi.dispatch.WorkflowDispatchPublisher;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionRepository;
import io.workflow.domain.runtime.spi.persistence.WorkflowStoredExecution;
import io.workflow.domain.runtime.spi.timer.WorkflowTimerScheduler;

import java.time.Instant;
import java.util.Objects;

public final class WorkflowTransitionRecorder {

    private final WorkflowExecutionRepository executionRepository;
    private final WorkflowDispatchPublisher dispatchPublisher;
    private final WorkflowTimerScheduler timerScheduler;

    public WorkflowTransitionRecorder(
            WorkflowExecutionRepository executionRepository,
            WorkflowDispatchPublisher dispatchPublisher,
            WorkflowTimerScheduler timerScheduler
    ) {
        this.executionRepository = Objects.requireNonNull(executionRepository, "executionRepository");
        this.dispatchPublisher = Objects.requireNonNull(dispatchPublisher, "dispatchPublisher");
        this.timerScheduler = Objects.requireNonNull(timerScheduler, "timerScheduler");
    }

    public WorkflowStoredExecution createAndRecord(
            WorkflowStoredExecution initial,
            WorkflowTransition transition
    ) {
        WorkflowStoredExecution saved = executionRepository.create(initial);
        recordSideEffects(saved.state().executionId(), transition);
        return saved;
    }

    public WorkflowStoredExecution persistIfChanged(
            WorkflowStoredExecution previous,
            WorkflowTransition transition,
            Instant now
    ) {
        boolean unchanged = transition.state().equals(previous.state())
                && transition.dispatches().isEmpty()
                && transition.timers().isEmpty();
        if (unchanged) {
            return previous;
        }
        WorkflowStoredExecution next = new WorkflowStoredExecution(
                previous.callerScope(),
                previous.payloadVersion(),
                previous.idempotencyKey(),
                transition.state(),
                previous.createdAt(),
                now,
                previous.version()
        );
        WorkflowStoredExecution saved = executionRepository.save(next);
        recordSideEffects(saved.state().executionId(), transition);
        return saved;
    }

    private void recordSideEffects(String executionId, WorkflowTransition transition) {
        dispatchPublisher.publish(executionId, transition.dispatches());
        timerScheduler.schedule(executionId, transition.timers());
    }
}
