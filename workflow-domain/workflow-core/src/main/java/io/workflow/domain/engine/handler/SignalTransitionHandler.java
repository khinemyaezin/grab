package io.workflow.domain.engine.handler;

import io.workflow.domain.core.exception.WorkflowCorrelationException;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.core.retry.RetryPolicy;
import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.core.status.NodeExecutionStatus;
import io.workflow.domain.core.status.SignalDisposition;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.status.WorkflowSignalOutcome;
import io.workflow.domain.definition.model.CompensationDefinition;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.definition.node.TaskNode;
import io.workflow.domain.definition.node.WaitForSignalNode;
import io.workflow.domain.definition.node.WorkflowNode;
import io.workflow.domain.engine.compensation.CompensationOrchestrator;
import io.workflow.domain.engine.message.WorkflowSignal;
import io.workflow.domain.engine.message.WorkflowTimerIntent;
import io.workflow.domain.engine.policy.DefinitionIntegrityVerifier;
import io.workflow.domain.engine.policy.RetryScheduler;
import io.workflow.domain.engine.policy.SignalCorrelator;
import io.workflow.domain.engine.policy.WorkflowAdvancer;
import io.workflow.domain.engine.state.ExecutionStateUpdater;
import io.workflow.domain.engine.state.NodeExecution;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import io.workflow.domain.engine.state.WorkflowTransition;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class SignalTransitionHandler {

    private final DefinitionIntegrityVerifier integrityVerifier;
    private final SignalCorrelator correlator;
    private final RetryScheduler retryScheduler;
    private final WorkflowAdvancer advancer;

    public SignalTransitionHandler(
            DefinitionIntegrityVerifier integrityVerifier,
            SignalCorrelator correlator,
            RetryScheduler retryScheduler,
            WorkflowAdvancer advancer
    ) {
        this.integrityVerifier = Objects.requireNonNull(integrityVerifier, "integrityVerifier");
        this.correlator = Objects.requireNonNull(correlator, "correlator");
        this.retryScheduler = Objects.requireNonNull(retryScheduler, "retryScheduler");
        this.advancer = Objects.requireNonNull(advancer, "advancer");
    }

    public WorkflowTransition accept(
            WorkflowDefinition<?, ?> definition,
            WorkflowExecutionState state,
            WorkflowSignal signal,
            Instant now
    ) {
        integrityVerifier.verify(definition, state);
        Objects.requireNonNull(signal, "signal");
        Objects.requireNonNull(now, "now");
        if (!state.executionId().equals(signal.executionId())) {
            throw new WorkflowCorrelationException("Signal execution ID does not match state");
        }
        if (signal.payloadVersion() != state.payloadVersion()) {
            throw new WorkflowCorrelationException("Signal payload version does not match state");
        }
        Set<String> acceptedSignals = new LinkedHashSet<>(state.acceptedSignals());
        if (acceptedSignals.contains(signal.messageId())) {
            return WorkflowTransition.unchanged(state, SignalDisposition.DUPLICATE);
        }
        Map<String, NodeExecution> nodes = new LinkedHashMap<>(state.nodes());
        Map<String, NodeExecution> compensationNodes = new LinkedHashMap<>(state.compensationNodes());
        NodeExecution node = correlator.resolve(signal, nodes, compensationNodes);
        boolean staleAttempt = signal.attempt() < node.attempts();
        if (staleAttempt && signal.outcome() == WorkflowSignalOutcome.FAILED) {
            acceptedSignals.add(signal.messageId());
            WorkflowExecutionState staleState = ExecutionStateUpdater.from(state)
                    .nodes(nodes)
                    .compensationNodes(compensationNodes)
                    .acceptedSignals(acceptedSignals)
                    .build();
            return new WorkflowTransition(staleState, List.of(), List.of(), SignalDisposition.IGNORED_STALE);
        }
        if (node.status() == NodeExecutionStatus.SUCCEEDED || node.status() == NodeExecutionStatus.COMPENSATED) {
            throw new WorkflowCorrelationException("Contradictory outcome for completed operation");
        }
        if (staleAttempt) {
            throw new WorkflowCorrelationException("Signal attempt is stale");
        }
        boolean invalidAttempt = signal.attempt() > node.attempts()
                || !Objects.equals(signal.attemptId(), node.attemptId())
                || node.status() != NodeExecutionStatus.DISPATCHED;
        if (invalidAttempt) {
            throw new WorkflowCorrelationException("Signal does not match the active attempt");
        }
        validateSucceededPayload(definition, signal);
        acceptedSignals.add(signal.messageId());
        Map<String, Object> outputs = new LinkedHashMap<>(state.outputs());

        if (signal.outcome() == WorkflowSignalOutcome.SUCCEEDED) {
            NodeExecution updated = node.succeed(signal.payload());
            if (signal.phase() == WorkflowPhase.COMPENSATION) {
                compensationNodes.put(signal.nodeId(), updated);
            } else {
                nodes.put(signal.nodeId(), updated);
                outputs.put(signal.nodeId(), signal.payload());
            }
        } else if (signal.outcome() == WorkflowSignalOutcome.UNKNOWN) {
            NodeExecution updated = node.unknown(signal.error());
            if (signal.phase() == WorkflowPhase.COMPENSATION) {
                compensationNodes.put(signal.nodeId(), updated);
            } else {
                nodes.put(signal.nodeId(), updated);
            }
            WorkflowExecutionState attention = ExecutionStateUpdater.from(state)
                    .status(ExecutionStatus.NEEDS_ATTENTION)
                    .nodes(nodes)
                    .compensationNodes(compensationNodes)
                    .outputs(outputs)
                    .acceptedSignals(acceptedSignals)
                    .failureReason(signal.error())
                    .build();
            return new WorkflowTransition(attention, List.of(), List.of(), SignalDisposition.ACCEPTED);
        } else {
            return handleFailedSignal(
                    definition, state, signal, node, now,
                    nodes, compensationNodes, outputs, acceptedSignals
            );
        }

        WorkflowExecutionState updated = ExecutionStateUpdater.from(state)
                .nodes(nodes)
                .compensationNodes(compensationNodes)
                .outputs(outputs)
                .acceptedSignals(acceptedSignals)
                .build();
        return advancer.advance(definition, updated, now, SignalDisposition.ACCEPTED);
    }

    private WorkflowTransition handleFailedSignal(
            WorkflowDefinition<?, ?> definition,
            WorkflowExecutionState state,
            WorkflowSignal signal,
            NodeExecution node,
            Instant now,
            Map<String, NodeExecution> nodes,
            Map<String, NodeExecution> compensationNodes,
            Map<String, Object> outputs,
            Set<String> acceptedSignals
    ) {
        if (signal.phase() == WorkflowPhase.COMPENSATION) {
            String sourceId = CompensationOrchestrator.sourceNodeId(signal.nodeId());
            TaskNode<?, ?, ?, ?> source = (TaskNode<?, ?, ?, ?>) integrityVerifier.requireNode(definition, sourceId);
            CompensationDefinition<?, ?, ?> compensationDef = source.compensation().orElseThrow();
            RetryScheduler.Decision decision = retryScheduler.afterFailure(
                    node, compensationDef.retryPolicy(), signal, now
            );
            compensationNodes.put(signal.nodeId(), decision.state());
            WorkflowTimerIntent retryTimer = decision.timer();
            WorkflowExecutionState updated = ExecutionStateUpdater.from(state)
                    .status(ExecutionStatus.COMPENSATING)
                    .nodes(nodes)
                    .compensationNodes(compensationNodes)
                    .outputs(outputs)
                    .acceptedSignals(acceptedSignals)
                    .build();
            WorkflowTransition transition = advancer.advance(definition, updated, now, SignalDisposition.ACCEPTED);
            return retryTimer == null ? transition : transition.withAdditionalTimer(retryTimer);
        }
        WorkflowNode workflowNode = integrityVerifier.requireNode(definition, signal.nodeId());
        RetryPolicy policy = workflowNode instanceof TaskNode<?, ?, ?, ?> task ? task.retryPolicy() : RetryPolicy.DEFAULT;
        RetryScheduler.Decision decision = retryScheduler.afterFailure(node, policy, signal, now);
        nodes.put(signal.nodeId(), decision.state());
        if (decision.timer() != null) {
            WorkflowExecutionState updated = ExecutionStateUpdater.from(state)
                    .status(ExecutionStatus.WAITING)
                    .nodes(nodes)
                    .compensationNodes(compensationNodes)
                    .outputs(outputs)
                    .acceptedSignals(acceptedSignals)
                    .failureReason(signal.error())
                    .build();
            WorkflowTransition advanced = advancer.advance(definition, updated, now, SignalDisposition.ACCEPTED);
            return advanced.withAdditionalTimer(decision.timer());
        }
        WorkflowExecutionState updated = ExecutionStateUpdater.from(state)
                .nodes(nodes)
                .compensationNodes(compensationNodes)
                .outputs(outputs)
                .acceptedSignals(acceptedSignals)
                .build();
        return advancer.advance(definition, updated, now, SignalDisposition.ACCEPTED);
    }

    private static void validateSucceededPayload(WorkflowDefinition<?, ?> definition, WorkflowSignal signal) {
        if (signal.outcome() != WorkflowSignalOutcome.SUCCEEDED) {
            return;
        }
        if (signal.payload() == null) {
            throw new IllegalArgumentException("Successful workflow outcomes require a non-null payload");
        }
        if (signal.phase() == WorkflowPhase.FORWARD) {
            WorkflowNode definitionNode = definition.nodes().get(signal.nodeId());
            Class<?> expected = definitionNode instanceof WaitForSignalNode<?, ?> wait
                    ? wait.payloadType()
                    : definitionNode.outputType();
            if (!expected.isInstance(signal.payload())) {
                throw new IllegalArgumentException("Workflow outcome type does not match " + expected.getName());
            }
        } else if (signal.payload() != WorkflowUnit.INSTANCE) {
            throw new WorkflowCorrelationException("Compensation acknowledgement requires the unit payload");
        }
    }
}
