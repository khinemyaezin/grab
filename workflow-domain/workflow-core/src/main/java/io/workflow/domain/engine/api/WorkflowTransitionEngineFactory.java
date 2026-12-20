package io.workflow.domain.engine.api;

import io.workflow.domain.engine.compensation.CompensationOrchestrator;
import io.workflow.domain.engine.compensation.ReverseDependencyWavePlanner;
import io.workflow.domain.engine.handler.SignalTransitionHandler;
import io.workflow.domain.engine.handler.StartTransitionHandler;
import io.workflow.domain.engine.handler.TimerTransitionHandler;
import io.workflow.domain.engine.policy.DefinitionIntegrityVerifier;
import io.workflow.domain.engine.policy.ForwardDispatchStrategy;
import io.workflow.domain.engine.policy.NodeProgressionEvaluator;
import io.workflow.domain.engine.policy.RetryScheduler;
import io.workflow.domain.engine.policy.SignalCorrelator;
import io.workflow.domain.engine.policy.WorkflowAdvancer;

import java.util.Objects;

public final class WorkflowTransitionEngineFactory {

    private WorkflowTransitionEngineFactory() {
    }

    public static WorkflowTransitionEngine create() {
        return create(WorkflowEngineConfig.defaults());
    }

    public static WorkflowTransitionEngine create(WorkflowEngineConfig config) {
        Objects.requireNonNull(config, "config");
        DefinitionIntegrityVerifier integrityVerifier = new DefinitionIntegrityVerifier();
        NodeProgressionEvaluator progression = new NodeProgressionEvaluator();
        ForwardDispatchStrategy forwardDispatch = new ForwardDispatchStrategy(config.parallelLimit(), progression);
        CompensationOrchestrator compensation = new CompensationOrchestrator(
                config.parallelLimit(),
                new ReverseDependencyWavePlanner()
        );
        WorkflowAdvancer advancer = new WorkflowAdvancer(
                integrityVerifier,
                progression,
                forwardDispatch,
                compensation
        );
        SignalCorrelator correlator = new SignalCorrelator();
        RetryScheduler retryScheduler = new RetryScheduler();

        StartTransitionHandler startHandler = new StartTransitionHandler(advancer);
        SignalTransitionHandler signalHandler = new SignalTransitionHandler(
                integrityVerifier,
                correlator,
                retryScheduler,
                advancer
        );
        TimerTransitionHandler timerHandler = new TimerTransitionHandler(
                integrityVerifier,
                signalHandler,
                compensation,
                advancer
        );
        return new DefaultWorkflowTransitionEngine(startHandler, signalHandler, timerHandler);
    }
}
