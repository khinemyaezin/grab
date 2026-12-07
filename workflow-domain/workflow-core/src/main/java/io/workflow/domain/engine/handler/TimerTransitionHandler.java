package io.workflow.domain.engine.handler;

import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.core.status.NodeExecutionStatus;
import io.workflow.domain.core.status.SignalDisposition;
import io.workflow.domain.core.status.TimerPurpose;
import io.workflow.domain.core.status.WorkflowFailureClassification;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.status.WorkflowSignalOutcome;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.definition.node.DelayNode;
import io.workflow.domain.definition.node.WorkflowNode;
import io.workflow.domain.engine.compensation.CompensationOrchestrator;
import io.workflow.domain.engine.message.WorkflowSignal;
import io.workflow.domain.engine.message.WorkflowTimer;
import io.workflow.domain.engine.policy.DefinitionIntegrityVerifier;
import io.workflow.domain.engine.policy.WorkflowAdvancer;
import io.workflow.domain.engine.state.ExecutionStateUpdater;
import io.workflow.domain.engine.state.NodeExecution;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import io.workflow.domain.engine.state.WorkflowTransition;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class TimerTransitionHandler {

    private final DefinitionIntegrityVerifier integrityVerifier;
    private final SignalTransitionHandler signalHandler;
    private final CompensationOrchestrator compensation;
    private final WorkflowAdvancer advancer;

    public TimerTransitionHandler(
            DefinitionIntegrityVerifier integrityVerifier,
            SignalTransitionHandler signalHandler,
            CompensationOrchestrator compensation,
            WorkflowAdvancer advancer
    ) {
        this.integrityVerifier = Objects.requireNonNull(integrityVerifier, "integrityVerifier");
        this.signalHandler = Objects.requireNonNull(signalHandler, "signalHandler");
        this.compensation = Objects.requireNonNull(compensation, "compensation");
        this.advancer = Objects.requireNonNull(advancer, "advancer");
    }

    public WorkflowTransition onTimer(
            WorkflowDefinition<?, ?> definition,
            WorkflowExecutionState state,
            WorkflowTimer timer,
            Instant now
    ) {
        integrityVerifier.verify(definition, state);
        Objects.requireNonNull(timer, "timer");
        Objects.requireNonNull(now, "now");
        if (state.status().isTerminal()) {
            return WorkflowTransition.unchanged(state, SignalDisposition.DUPLICATE);
        }
        Map<String, NodeExecution> nodes = new LinkedHashMap<>(state.nodes());
        NodeExecution node = timer.phase() == WorkflowPhase.COMPENSATION
                ? state.compensationNodes().get(timer.nodeId())
                : nodes.get(timer.nodeId());
        boolean staleTimer = node == null
                || !Objects.equals(node.logicalOperationId(), timer.logicalOperationId())
                || node.generation() != timer.generation();
        if (staleTimer) {
            return WorkflowTransition.unchanged(state, SignalDisposition.IGNORED_STALE);
        }
        Instant scheduledTime = timer.purpose() == TimerPurpose.RETRY ? node.retryAt() : node.deadline();
        if (scheduledTime == null || now.isBefore(scheduledTime) || now.isBefore(timer.dueAt())) {
            return WorkflowTransition.unchanged(state, SignalDisposition.IGNORED_STALE);
        }
        WorkflowNode targetNode = definition.nodes().get(timer.nodeId());
        if (timer.purpose() == TimerPurpose.RETRY && node.status() == NodeExecutionStatus.RETRY_WAIT) {
            return handleRetryTimer(definition, state, timer, node, nodes, now);
        }
        if (timer.purpose() == TimerPurpose.DELAY
                && timer.phase() == WorkflowPhase.FORWARD
                && targetNode instanceof DelayNode<?>
                && node.status() == NodeExecutionStatus.DISPATCHED) {
            WorkflowSignal completedDelay = syntheticSignal(
                    "timer:" + timer.nodeId(),
                    state,
                    timer,
                    node,
                    WorkflowSignalOutcome.SUCCEEDED,
                    WorkflowUnit.INSTANCE,
                    null,
                    now
            );
            return signalHandler.accept(definition, state, completedDelay, now);
        }
        if (timer.purpose() == TimerPurpose.DEADLINE
                && node.status() == NodeExecutionStatus.DISPATCHED
                && !(targetNode instanceof DelayNode<?>)) {
            WorkflowSignal timeoutSignal = syntheticSignal(
                    "timeout:" + timer.nodeId() + ":" + node.generation(),
                    state,
                    timer,
                    node,
                    WorkflowSignalOutcome.UNKNOWN,
                    null,
                    "deadline elapsed; outcome is unknown",
                    now
            );
            return signalHandler.accept(definition, state, timeoutSignal, now);
        }
        return WorkflowTransition.unchanged(state, SignalDisposition.IGNORED_STALE);
    }

    private WorkflowTransition handleRetryTimer(
            WorkflowDefinition<?, ?> definition,
            WorkflowExecutionState state,
            WorkflowTimer timer,
            NodeExecution node,
            Map<String, NodeExecution> nodes,
            Instant now
    ) {
        if (node.deadline() != null && !now.isBefore(node.deadline())) {
            Map<String, NodeExecution> timeoutNodes = new LinkedHashMap<>(state.nodes());
            Map<String, NodeExecution> timeoutCompNodes = new LinkedHashMap<>(state.compensationNodes());
            NodeExecution unknown = node.unknown("node deadline elapsed before retry dispatch");
            if (timer.phase() == WorkflowPhase.COMPENSATION) {
                timeoutCompNodes.put(timer.nodeId(), unknown);
            } else {
                timeoutNodes.put(timer.nodeId(), unknown);
            }
            WorkflowExecutionState attention = ExecutionStateUpdater.from(state)
                    .status(ExecutionStatus.NEEDS_ATTENTION)
                    .nodes(timeoutNodes)
                    .compensationNodes(timeoutCompNodes)
                    .failureReason("node deadline elapsed before retry dispatch")
                    .build();
            return new WorkflowTransition(attention, List.of(), List.of(), SignalDisposition.ACCEPTED);
        }
        if (timer.phase() == WorkflowPhase.COMPENSATION) {
            Map<String, NodeExecution> compNodes = new LinkedHashMap<>(state.compensationNodes());
            compNodes.put(timer.nodeId(), node.retryPending());
            WorkflowExecutionState updated = ExecutionStateUpdater.from(state)
                    .status(ExecutionStatus.COMPENSATING)
                    .nodes(nodes)
                    .compensationNodes(compNodes)
                    .build();
            return compensation.startOrFinish(definition, updated, now, SignalDisposition.ACCEPTED);
        }
        nodes.put(timer.nodeId(), node.retryPending());
        WorkflowExecutionState running = ExecutionStateUpdater.from(state)
                .status(ExecutionStatus.RUNNING)
                .nodes(nodes)
                .build();
        return advancer.advance(definition, running, now, SignalDisposition.ACCEPTED);
    }

    private static WorkflowSignal syntheticSignal(
            String messageId,
            WorkflowExecutionState state,
            WorkflowTimer timer,
            NodeExecution node,
            WorkflowSignalOutcome outcome,
            Object payload,
            String error,
            Instant now
    ) {
        return new WorkflowSignal(
                messageId,
                state.executionId(),
                timer.nodeId(),
                node.logicalOperationId(),
                node.attemptId(),
                node.attempts(),
                timer.phase(),
                outcome,
                payload,
                WorkflowFailureClassification.UNCLASSIFIED,
                null,
                error,
                state.payloadVersion(),
                now
        );
    }
}
