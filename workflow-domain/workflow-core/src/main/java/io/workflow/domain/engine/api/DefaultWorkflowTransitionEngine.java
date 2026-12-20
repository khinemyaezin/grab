package io.workflow.domain.engine.api;

import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.engine.handler.SignalTransitionHandler;
import io.workflow.domain.engine.handler.StartTransitionHandler;
import io.workflow.domain.engine.handler.TimerTransitionHandler;
import io.workflow.domain.engine.message.WorkflowSignal;
import io.workflow.domain.engine.message.WorkflowTimer;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import io.workflow.domain.engine.state.WorkflowTransition;

import java.time.Instant;
import java.util.Objects;

public final class DefaultWorkflowTransitionEngine implements WorkflowTransitionEngine {

    private final StartTransitionHandler startHandler;
    private final SignalTransitionHandler signalHandler;
    private final TimerTransitionHandler timerHandler;

    public DefaultWorkflowTransitionEngine(
            StartTransitionHandler startHandler,
            SignalTransitionHandler signalHandler,
            TimerTransitionHandler timerHandler
    ) {
        this.startHandler = Objects.requireNonNull(startHandler, "startHandler");
        this.signalHandler = Objects.requireNonNull(signalHandler, "signalHandler");
        this.timerHandler = Objects.requireNonNull(timerHandler, "timerHandler");
    }

    @Override
    public <I, O> WorkflowTransition start(
            WorkflowDefinition<I, O> definition,
            String executionId,
            String callerScope,
            int payloadVersion,
            I input,
            Instant now
    ) {
        return startHandler.start(definition, executionId, callerScope, payloadVersion, input, now);
    }

    @Override
    public WorkflowTransition accept(
            WorkflowDefinition<?, ?> definition,
            WorkflowExecutionState state,
            WorkflowSignal signal,
            Instant now
    ) {
        return signalHandler.accept(definition, state, signal, now);
    }

    @Override
    public WorkflowTransition onTimer(
            WorkflowDefinition<?, ?> definition,
            WorkflowExecutionState state,
            WorkflowTimer timer,
            Instant now
    ) {
        return timerHandler.onTimer(definition, state, timer, now);
    }
}
