package io.workflow.domain.engine.compensation;

import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.core.status.NodeExecutionStatus;
import io.workflow.domain.core.status.SignalDisposition;
import io.workflow.domain.core.status.TimerPurpose;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.validation.WorkflowPreconditions;
import io.workflow.domain.definition.model.CompensationDefinition;
import io.workflow.domain.definition.model.TaskCompensationMode;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.definition.node.TaskNode;
import io.workflow.domain.definition.node.WorkflowNode;
import io.workflow.domain.definition.validation.WorkflowDefinitionValidator;
import io.workflow.domain.engine.message.WorkflowDispatch;
import io.workflow.domain.engine.message.WorkflowTimerIntent;
import io.workflow.domain.engine.policy.SignalCorrelator;
import io.workflow.domain.engine.state.ExecutionStateUpdater;
import io.workflow.domain.engine.state.NodeExecution;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import io.workflow.domain.engine.state.WorkflowTransition;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class CompensationOrchestrator {

    private final int parallelLimit;
    private final ReverseDependencyWavePlanner planner;

    public CompensationOrchestrator(int parallelLimit, ReverseDependencyWavePlanner planner) {
        this.parallelLimit = WorkflowPreconditions.requirePositive(parallelLimit, "parallelLimit");
        this.planner = Objects.requireNonNull(planner, "planner");
    }

    public WorkflowTransition startOrFinish(
            WorkflowDefinition<?, ?> definition,
            WorkflowExecutionState state,
            Instant now,
            SignalDisposition disposition
    ) {
        Set<String> succeededTasks = new LinkedHashSet<>();
        List<TaskNode<?, ?, ?, ?>> subsumedTasks = new ArrayList<>();
        boolean irreversible = false;
        for (WorkflowNode workflowNode : definition.nodes().values()) {
            if (workflowNode instanceof TaskNode<?, ?, ?, ?> task) {
                NodeExecution execution = state.nodes().get(task.id());
                if (execution != null && execution.status() == NodeExecutionStatus.SUCCEEDED) {
                    TaskCompensationMode mode = task.compensationMode();
                    if (mode == TaskCompensationMode.COMPENSATED) {
                        succeededTasks.add(task.id());
                    } else if (mode == TaskCompensationMode.SUBSUMED_BY_PARENT) {
                        subsumedTasks.add(task);
                    } else if (mode == TaskCompensationMode.IRREVERSIBLE) {
                        irreversible = true;
                    }
                }
            }
        }
        for (TaskNode<?, ?, ?, ?> subsumedTask : subsumedTasks) {
            Optional<String> parentRef = subsumedTask.subsumedByNodeId();
            if (parentRef.isEmpty() || !succeededTasks.contains(parentRef.orElseThrow())) {
                irreversible = true;
            }
        }
        if (irreversible) {
            WorkflowExecutionState attention = ExecutionStateUpdater.from(state)
                    .status(ExecutionStatus.NEEDS_ATTENTION)
                    .failureReason("successful task has no compensation")
                    .build();
            return new WorkflowTransition(attention, List.of(), List.of(), disposition);
        }
        CompensationPlan plan = planner.plan(definition, succeededTasks);
        if (plan.isEmpty()) {
            WorkflowExecutionState done = ExecutionStateUpdater.from(state)
                    .status(ExecutionStatus.COMPENSATED)
                    .build();
            return new WorkflowTransition(done, List.of(), List.of(), disposition);
        }
        Map<String, NodeExecution> compensationNodes = new LinkedHashMap<>(state.compensationNodes());
        List<CompensationAction> allActions = plan.waves().stream().flatMap(List::stream).toList();
        for (CompensationAction action : allActions) {
            String compensationNodeId = compensationNodeId(action.nodeId());
            if (!compensationNodes.containsKey(compensationNodeId)) {
                NodeExecution source = state.nodes().get(action.nodeId());
                TaskNode<?, ?, ?, ?> task = (TaskNode<?, ?, ?, ?>) definition.nodes().get(action.nodeId());
                CompensationDefinition<?, ?, ?> compensationDef = task.compensation().orElseThrow();
                Object compensationInput = compensationDef.buildInput(source.input(), source.output());
                NodeExecution obligation = NodeExecution.pendingCompensation(compensationNodeId, compensationInput);
                compensationNodes.put(compensationNodeId, obligation);
            }
        }
        WorkflowExecutionState compensating = ExecutionStateUpdater.from(state)
                .status(ExecutionStatus.COMPENSATING)
                .compensationNodes(compensationNodes)
                .build();
        return dispatch(compensating, plan, now, disposition);
    }

    public WorkflowTransition dispatch(
            WorkflowExecutionState state,
            CompensationPlan plan,
            Instant now,
            SignalDisposition disposition
    ) {
        Map<String, NodeExecution> compensationNodes = new LinkedHashMap<>(state.compensationNodes());
        List<WorkflowDispatch> dispatches = new ArrayList<>();
        List<WorkflowTimerIntent> timers = new ArrayList<>();
        int existingDispatches = (int) compensationNodes.values().stream()
                .filter(node -> node.status() == NodeExecutionStatus.DISPATCHED)
                .count();
        boolean hasFailure = compensationNodes.values().stream()
                .anyMatch(node -> node.status() == NodeExecutionStatus.FAILED
                        || node.status() == NodeExecutionStatus.UNKNOWN);
        if (hasFailure) {
            WorkflowExecutionState attention = ExecutionStateUpdater.from(state)
                    .status(ExecutionStatus.NEEDS_ATTENTION)
                    .compensationNodes(compensationNodes)
                    .failureReason("compensation failed")
                    .build();
            return new WorkflowTransition(attention, List.of(), List.of(), disposition);
        }
        for (List<CompensationAction> wave : plan.waves()) {
            boolean wavePending = wave.stream().anyMatch(
                    action -> compensationNodes.get(compensationNodeId(action.nodeId())).status()
                            != NodeExecutionStatus.COMPENSATED
            );
            if (!wavePending) {
                continue;
            }
            for (CompensationAction action : wave) {
                if (dispatches.size() + existingDispatches >= parallelLimit) {
                    break;
                }
                String id = compensationNodeId(action.nodeId());
                NodeExecution execution = compensationNodes.get(id);
                if (execution.status() == NodeExecutionStatus.ACTIVE
                        || execution.status() == NodeExecutionStatus.PENDING) {
                    String logical = state.executionId() + ":compensation:" + action.nodeId();
                    String attemptId = SignalCorrelator.attemptId(logical, execution.attempts() + 1);
                    Instant deadline = execution.deadline() == null ? now.plus(action.timeout()) : execution.deadline();
                    NodeExecution dispatched = execution.dispatch(logical, attemptId, execution.input(), deadline);
                    compensationNodes.put(id, dispatched);
                    WorkflowDispatch dispatch = new WorkflowDispatch(
                            state.callerScope(),
                            state.workflowName(),
                            state.definitionVersion(),
                            state.payloadVersion(),
                            id,
                            action.operation(),
                            logical,
                            attemptId,
                            dispatched.attempts(),
                            WorkflowPhase.COMPENSATION,
                            execution.input()
                    );
                    dispatches.add(dispatch);
                    WorkflowTimerIntent timer = new WorkflowTimerIntent(
                            id,
                            logical,
                            TimerPurpose.DEADLINE,
                            dispatched.generation(),
                            deadline,
                            WorkflowPhase.COMPENSATION
                    );
                    timers.add(timer);
                }
            }
            break;
        }
        boolean allCompensated = compensationNodes.values().stream()
                .allMatch(node -> node.status() == NodeExecutionStatus.COMPENSATED);
        if (allCompensated) {
            WorkflowExecutionState done = ExecutionStateUpdater.from(state)
                    .status(ExecutionStatus.COMPENSATED)
                    .compensationNodes(compensationNodes)
                    .build();
            return new WorkflowTransition(done, List.of(), List.of(), disposition);
        }
        WorkflowExecutionState inProgress = ExecutionStateUpdater.from(state)
                .status(ExecutionStatus.COMPENSATING)
                .compensationNodes(compensationNodes)
                .build();
        return new WorkflowTransition(inProgress, dispatches, timers, disposition);
    }

    public static String compensationNodeId(String forwardNodeId) {
        return WorkflowDefinitionValidator.COMPENSATION_PREFIX + forwardNodeId;
    }

    public static String sourceNodeId(String compensationNodeId) {
        if (compensationNodeId.startsWith(WorkflowDefinitionValidator.COMPENSATION_PREFIX)) {
            return compensationNodeId.substring(WorkflowDefinitionValidator.COMPENSATION_PREFIX.length());
        }
        return compensationNodeId;
    }
}
