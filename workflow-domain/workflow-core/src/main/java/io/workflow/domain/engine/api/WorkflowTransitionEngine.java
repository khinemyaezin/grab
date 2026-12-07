package io.workflow.domain.engine.api;

import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.engine.message.WorkflowSignal;
import io.workflow.domain.engine.message.WorkflowTimer;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import io.workflow.domain.engine.state.WorkflowTransition;

import java.time.Instant;

public interface WorkflowTransitionEngine {

    <I, O> WorkflowTransition start(
            WorkflowDefinition<I, O> definition,
            String executionId,
            String callerScope,
            int payloadVersion,
            I input,
            Instant now
    );

    WorkflowTransition accept(
            WorkflowDefinition<?, ?> definition,
            WorkflowExecutionState state,
            WorkflowSignal signal,
            Instant now
    );

    WorkflowTransition onTimer(
            WorkflowDefinition<?, ?> definition,
            WorkflowExecutionState state,
            WorkflowTimer timer,
            Instant now
    );
}
