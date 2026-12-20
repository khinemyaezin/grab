package io.workflow.domain.engine.policy;

import io.workflow.domain.core.status.NodeExecutionStatus;
import io.workflow.domain.core.status.TimerPurpose;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.validation.WorkflowPreconditions;
import io.workflow.domain.definition.node.DelayNode;
import io.workflow.domain.definition.node.MapNode;
import io.workflow.domain.definition.node.ParallelNode;
import io.workflow.domain.definition.node.SequenceNode;
import io.workflow.domain.definition.node.TaskNode;
import io.workflow.domain.definition.node.WaitForSignalNode;
import io.workflow.domain.definition.node.WorkflowNode;
import io.workflow.domain.engine.message.WorkflowDispatch;
import io.workflow.domain.engine.message.WorkflowTimerIntent;
import io.workflow.domain.engine.state.NodeExecution;
import io.workflow.domain.engine.state.WorkflowExecutionState;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class ForwardDispatchStrategy {

    private final int parallelLimit;
    private final NodeProgressionEvaluator progression;

    public ForwardDispatchStrategy(int parallelLimit, NodeProgressionEvaluator progression) {
        this.parallelLimit = WorkflowPreconditions.requirePositive(parallelLimit, "parallelLimit");
        this.progression = Objects.requireNonNull(progression, "progression");
    }

    public void dispatchLeaves(
            WorkflowNode node,
            Map<String, NodeExecution> nodes,
            List<WorkflowDispatch> dispatches,
            List<WorkflowTimerIntent> timers,
            WorkflowExecutionState state,
            Instant now,
            int existingDispatches
    ) {
        if (dispatches.size() + existingDispatches >= parallelLimit) {
            return;
        }
        NodeExecution execution = nodes.get(node.id());
        switch (node) {
            case TaskNode<?, ?, ?, ?> task -> dispatchTask(task, execution, nodes, dispatches, timers, state, now);
            case WaitForSignalNode<?, ?> wait -> dispatchWait(wait, execution, nodes, timers, state, now);
            case DelayNode<?> delay -> dispatchDelay(delay, execution, nodes, timers, state, now);
            case MapNode<?, ?> map -> { }
            case SequenceNode<?> sequence -> dispatchSequence(
                    sequence, execution, nodes, dispatches, timers, state, now, existingDispatches
            );
            case ParallelNode<?> parallel -> dispatchParallel(
                    parallel, execution, nodes, dispatches, timers, state, now, existingDispatches
            );
        }
    }

    private void dispatchTask(
            TaskNode<?, ?, ?, ?> task,
            NodeExecution execution,
            Map<String, NodeExecution> nodes,
            List<WorkflowDispatch> dispatches,
            List<WorkflowTimerIntent> timers,
            WorkflowExecutionState state,
            Instant now
    ) {
        NodeExecutionStatus status = execution.status();
        if (status != NodeExecutionStatus.ACTIVE && status != NodeExecutionStatus.PENDING) {
            return;
        }
        validateInput(task.inputType(), execution.input());
        String logical = state.executionId() + ":forward:" + task.id();
        String attemptId = SignalCorrelator.attemptId(logical, execution.attempts() + 1);
        Instant deadline = execution.deadline() == null ? now.plus(task.timeout()) : execution.deadline();
        NodeExecution dispatched = execution.dispatch(logical, attemptId, execution.input(), deadline);
        nodes.put(task.id(), dispatched);
        dispatches.add(new WorkflowDispatch(
                state.callerScope(),
                state.workflowName(),
                state.definitionVersion(),
                state.payloadVersion(),
                task.id(),
                task.operation(),
                logical,
                attemptId,
                dispatched.attempts(),
                WorkflowPhase.FORWARD,
                execution.input()
        ));
        timers.add(new WorkflowTimerIntent(
                task.id(),
                logical,
                TimerPurpose.DEADLINE,
                dispatched.generation(),
                deadline,
                WorkflowPhase.FORWARD
        ));
    }

    private void dispatchWait(
            WaitForSignalNode<?, ?> wait,
            NodeExecution execution,
            Map<String, NodeExecution> nodes,
            List<WorkflowTimerIntent> timers,
            WorkflowExecutionState state,
            Instant now
    ) {
        NodeExecutionStatus status = execution.status();
        if (status != NodeExecutionStatus.ACTIVE && status != NodeExecutionStatus.PENDING) {
            return;
        }
        String logical = state.executionId() + ":forward:" + wait.id();
        String attemptId = SignalCorrelator.attemptId(logical, execution.attempts() + 1);
        Instant deadline = now.plus(wait.timeout());
        NodeExecution dispatched = execution.dispatch(logical, attemptId, execution.input(), deadline);
        nodes.put(wait.id(), dispatched);
        timers.add(new WorkflowTimerIntent(
                wait.id(),
                logical,
                TimerPurpose.DEADLINE,
                dispatched.generation(),
                deadline,
                WorkflowPhase.FORWARD
        ));
    }

    private void dispatchDelay(
            DelayNode<?> delay,
            NodeExecution execution,
            Map<String, NodeExecution> nodes,
            List<WorkflowTimerIntent> timers,
            WorkflowExecutionState state,
            Instant now
    ) {
        NodeExecutionStatus status = execution.status();
        if (status != NodeExecutionStatus.ACTIVE && status != NodeExecutionStatus.PENDING) {
            return;
        }
        String logical = state.executionId() + ":forward:" + delay.id();
        String attemptId = SignalCorrelator.attemptId(logical, execution.attempts() + 1);
        Instant due = now.plus(delay.delay());
        NodeExecution dispatched = execution.dispatch(logical, attemptId, execution.input(), due);
        nodes.put(delay.id(), dispatched);
        timers.add(new WorkflowTimerIntent(
                delay.id(),
                logical,
                TimerPurpose.DELAY,
                dispatched.generation(),
                due,
                WorkflowPhase.FORWARD
        ));
    }

    private void dispatchSequence(
            SequenceNode<?> sequence,
            NodeExecution execution,
            Map<String, NodeExecution> nodes,
            List<WorkflowDispatch> dispatches,
            List<WorkflowTimerIntent> timers,
            WorkflowExecutionState state,
            Instant now,
            int existingDispatches
    ) {
        if (execution == null || execution.status().isTerminal()) {
            return;
        }
        for (WorkflowNode child : sequence.children()) {
            NodeExecution childExecution = nodes.get(child.id());
            if (progression.isSettledForParent(child, childExecution)) {
                continue;
            }
            dispatchLeaves(child, nodes, dispatches, timers, state, now, existingDispatches);
            return;
        }
    }

    private void dispatchParallel(
            ParallelNode<?> parallel,
            NodeExecution execution,
            Map<String, NodeExecution> nodes,
            List<WorkflowDispatch> dispatches,
            List<WorkflowTimerIntent> timers,
            WorkflowExecutionState state,
            Instant now,
            int existingDispatches
    ) {
        if (execution == null || execution.status().isTerminal()) {
            return;
        }
        for (WorkflowNode branch : parallel.branches()) {
            if (dispatches.size() + existingDispatches >= parallelLimit) {
                return;
            }
            NodeExecution branchExecution = nodes.get(branch.id());
            if (!progression.isSettledForParent(branch, branchExecution)) {
                dispatchLeaves(branch, nodes, dispatches, timers, state, now, existingDispatches);
            }
        }
    }

    private static void validateInput(Class<?> expected, Object input) {
        if (input == null || !expected.isInstance(input)) {
            throw new IllegalArgumentException("Resolved input does not match node input type " + expected.getName());
        }
    }
}
