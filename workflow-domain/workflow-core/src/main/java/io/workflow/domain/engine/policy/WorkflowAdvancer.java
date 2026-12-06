package io.workflow.domain.engine.policy;

import io.workflow.domain.core.exception.WorkflowMappingException;
import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.core.status.NodeExecutionStatus;
import io.workflow.domain.core.status.SignalDisposition;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.definition.node.TaskNode;
import io.workflow.domain.engine.compensation.CompensationOrchestrator;
import io.workflow.domain.engine.message.WorkflowDispatch;
import io.workflow.domain.engine.message.WorkflowTimerIntent;
import io.workflow.domain.engine.state.ExecutionStateUpdater;
import io.workflow.domain.engine.state.NodeExecution;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import io.workflow.domain.engine.state.WorkflowTransition;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class WorkflowAdvancer {

    private final DefinitionIntegrityVerifier integrityVerifier;
    private final NodeProgressionEvaluator progression;
    private final ForwardDispatchStrategy forwardDispatch;
    private final CompensationOrchestrator compensation;

    public WorkflowAdvancer(
            DefinitionIntegrityVerifier integrityVerifier,
            NodeProgressionEvaluator progression,
            ForwardDispatchStrategy forwardDispatch,
            CompensationOrchestrator compensation
    ) {
        this.integrityVerifier = Objects.requireNonNull(integrityVerifier, "integrityVerifier");
        this.progression = Objects.requireNonNull(progression, "progression");
        this.forwardDispatch = Objects.requireNonNull(forwardDispatch, "forwardDispatch");
        this.compensation = Objects.requireNonNull(compensation, "compensation");
    }

    public WorkflowTransition advance(
            WorkflowDefinition<?, ?> definition,
            WorkflowExecutionState state,
            Instant now,
            SignalDisposition disposition
    ) {
        integrityVerifier.verify(definition, state);
        if (state.status().isTerminal()) {
            return WorkflowTransition.unchanged(state, disposition);
        }
        Map<String, NodeExecution> nodes = new LinkedHashMap<>(state.nodes());
        Map<String, Object> outputs = new LinkedHashMap<>(state.outputs());
        Map<String, Boolean> choices = new LinkedHashMap<>(state.choices());
        try {
            progression.reconcile(definition.root(), state.input(), nodes, choices, outputs);
        } catch (WorkflowMappingException exception) {
            WorkflowExecutionState incident = ExecutionStateUpdater.from(state)
                    .status(ExecutionStatus.NEEDS_ATTENTION)
                    .nodes(nodes)
                    .outputs(outputs)
                    .choices(choices)
                    .failureReason(exception.getMessage())
                    .build();
            return new WorkflowTransition(incident, List.of(), List.of(), disposition);
        }
        WorkflowExecutionState reconciled = ExecutionStateUpdater.from(state)
                .nodes(nodes)
                .outputs(outputs)
                .choices(choices)
                .build();

        NodeExecution root = nodes.get(definition.root().id());
        if (root.status() == NodeExecutionStatus.SUCCEEDED) {
            Object result = nodes.get(definition.outputNodeId()).output();
            outputs.put(definition.outputNodeId(), result);
            WorkflowExecutionState completed = ExecutionStateUpdater.from(reconciled)
                    .status(ExecutionStatus.COMPLETED)
                    .nodes(nodes)
                    .outputs(outputs)
                    .result(result)
                    .build();
            return new WorkflowTransition(completed, List.of(), List.of(), disposition);
        }
        if (root.status() == NodeExecutionStatus.FAILED || root.status() == NodeExecutionStatus.UNKNOWN) {
            return handleRootFailure(definition, reconciled, root, nodes, outputs, now, disposition);
        }
        List<WorkflowDispatch> dispatches = new ArrayList<>();
        List<WorkflowTimerIntent> timers = new ArrayList<>();
        int existingDispatches = (int) nodes.values().stream()
                .filter(node -> node.phase() == WorkflowPhase.FORWARD && node.status() == NodeExecutionStatus.DISPATCHED)
                .count();
        forwardDispatch.dispatchLeaves(
                definition.root(), nodes, dispatches, timers, reconciled, now, existingDispatches
        );
        ExecutionStatus status = dispatches.isEmpty() && timers.isEmpty()
                ? ExecutionStatus.WAITING
                : ExecutionStatus.RUNNING;
        WorkflowExecutionState next = ExecutionStateUpdater.from(reconciled)
                .status(status)
                .nodes(nodes)
                .outputs(outputs)
                .build();
        return new WorkflowTransition(next, dispatches, timers, disposition);
    }

    private WorkflowTransition handleRootFailure(
            WorkflowDefinition<?, ?> definition,
            WorkflowExecutionState reconciled,
            NodeExecution root,
            Map<String, NodeExecution> nodes,
            Map<String, Object> outputs,
            Instant now,
            SignalDisposition disposition
    ) {
        if (root.status() == NodeExecutionStatus.UNKNOWN) {
            WorkflowExecutionState attention = ExecutionStateUpdater.from(reconciled)
                    .status(ExecutionStatus.NEEDS_ATTENTION)
                    .nodes(nodes)
                    .outputs(outputs)
                    .failureReason(root.error())
                    .build();
            return new WorkflowTransition(attention, List.of(), List.of(), disposition);
        }
        WorkflowExecutionState failed = ExecutionStateUpdater.from(reconciled)
                .status(ExecutionStatus.COMPENSATING)
                .nodes(nodes)
                .outputs(outputs)
                .failureReason(root.error())
                .build();
        if (hasUnknownForward(definition, failed)) {
            WorkflowExecutionState attention = ExecutionStateUpdater.from(failed)
                    .status(ExecutionStatus.NEEDS_ATTENTION)
                    .failureReason("failed execution has an unresolved external outcome")
                    .build();
            return new WorkflowTransition(attention, List.of(), List.of(), disposition);
        }
        if (hasUnresolvedForward(definition, failed)) {
            return new WorkflowTransition(failed, List.of(), List.of(), disposition);
        }
        return compensation.startOrFinish(definition, failed, now, disposition);
    }

    private static boolean hasUnresolvedForward(WorkflowDefinition<?, ?> definition, WorkflowExecutionState state) {
        return state.nodes().values().stream().anyMatch(node -> node.phase() == WorkflowPhase.FORWARD
                && definition.nodes().get(node.nodeId()) instanceof TaskNode<?, ?, ?, ?>
                && (node.status() == NodeExecutionStatus.DISPATCHED || node.status() == NodeExecutionStatus.UNKNOWN));
    }

    private static boolean hasUnknownForward(WorkflowDefinition<?, ?> definition, WorkflowExecutionState state) {
        return state.nodes().values().stream().anyMatch(node -> node.phase() == WorkflowPhase.FORWARD
                && definition.nodes().get(node.nodeId()) instanceof TaskNode<?, ?, ?, ?>
                && node.status() == NodeExecutionStatus.UNKNOWN);
    }
}
