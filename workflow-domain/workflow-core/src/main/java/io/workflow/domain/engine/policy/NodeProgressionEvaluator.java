package io.workflow.domain.engine.policy;

import io.workflow.domain.core.status.NodeExecutionStatus;
import io.workflow.domain.definition.model.StepContext;
import io.workflow.domain.definition.node.ConditionalNode;
import io.workflow.domain.definition.node.DelayNode;
import io.workflow.domain.definition.node.MapNode;
import io.workflow.domain.definition.node.ParallelNode;
import io.workflow.domain.definition.node.SequenceNode;
import io.workflow.domain.definition.node.TaskNode;
import io.workflow.domain.definition.node.WaitForSignalNode;
import io.workflow.domain.definition.node.WorkflowNode;
import io.workflow.domain.engine.state.NodeExecution;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class NodeProgressionEvaluator {

    public void reconcile(
            WorkflowNode node,
            Object rootInput,
            Map<String, NodeExecution> nodes,
            Map<String, Boolean> choices,
            Map<String, Object> outputs
    ) {
        NodeExecution execution = nodes.get(node.id());
        if (execution == null || execution.status().isTerminal()) {
            return;
        }
        if (execution.status() == NodeExecutionStatus.PENDING) {
            if (shouldSkip(node, rootInput, nodes, choices, outputs)) {
                markSkipped(node, nodes);
                return;
            }
            if (node instanceof TaskNode<?, ?, ?, ?> task) {
                Object request = execution.input();
                if (request == null) {
                    StepContext<?> context = buildContext(rootInput, outputs, nodes);
                    request = task.request(context);
                }
                nodes.put(node.id(), execution.active(request));
                return;
            }
            execution = execution.active(null);
            nodes.put(node.id(), execution);
        }
        switch (node) {
            case TaskNode<?, ?, ?, ?> task -> { }
            case WaitForSignalNode<?, ?> wait -> { }
            case DelayNode<?> delay -> { }
            case MapNode<?, ?> map -> {
                StepContext<?> context = buildContext(rootInput, outputs, nodes);
                Object result = map.apply(context);
                nodes.put(node.id(), execution.succeed(result));
                outputs.put(node.id(), result);
            }
            case SequenceNode<?> sequence -> reconcileSequence(sequence, execution, rootInput, nodes, choices, outputs);
            case ParallelNode<?> parallel -> reconcileParallel(parallel, execution, rootInput, nodes, choices, outputs);
        }
    }

    public boolean isSettledForParent(WorkflowNode node, NodeExecution execution) {
        if (execution == null) {
            return false;
        }
        NodeExecutionStatus status = execution.status();
        return status == NodeExecutionStatus.SUCCEEDED || status == NodeExecutionStatus.SKIPPED;
    }

    private void reconcileSequence(
            SequenceNode<?> sequence,
            NodeExecution execution,
            Object rootInput,
            Map<String, NodeExecution> nodes,
            Map<String, Boolean> choices,
            Map<String, Object> outputs
    ) {
        for (WorkflowNode child : sequence.children()) {
            NodeExecution childExecution = nodes.get(child.id());
            if (isSettledForParent(child, childExecution)) {
                continue;
            }
            reconcile(child, rootInput, nodes, choices, outputs);
            childExecution = nodes.get(child.id());
            if (isSettledForParent(child, childExecution)) {
                continue;
            }
            if (isFatalForParent(childExecution)) {
                nodes.put(sequence.id(), execution.fail(childExecution.error()));
            }
            return;
        }
        nodes.put(sequence.id(), execution.succeed(null));
    }

    private void reconcileParallel(
            ParallelNode<?> parallel,
            NodeExecution execution,
            Object rootInput,
            Map<String, NodeExecution> nodes,
            Map<String, Boolean> choices,
            Map<String, Object> outputs
    ) {
        boolean allSettled = true;
        List<WorkflowNode> branches = parallel.branches();
        for (WorkflowNode branch : branches) {
            reconcile(branch, rootInput, nodes, choices, outputs);
            NodeExecution branchExecution = nodes.get(branch.id());
            if (isFatalForParent(branchExecution)) {
                nodes.put(parallel.id(), execution.fail(branchExecution.error()));
                return;
            }
            if (!isSettledForParent(branch, branchExecution)) {
                allSettled = false;
            }
        }
        if (allSettled) {
            nodes.put(parallel.id(), execution.succeed(null));
        }
    }

    private static boolean shouldSkip(
            WorkflowNode node,
            Object rootInput,
            Map<String, NodeExecution> nodes,
            Map<String, Boolean> choices,
            Map<String, Object> outputs
    ) {
        if (!(node instanceof ConditionalNode<?> conditional) || !conditional.hasCondition()) {
            return false;
        }
        Boolean run = choices.get(node.id());
        if (run == null) {
            StepContext<?> context = buildContext(rootInput, outputs, nodes);
            run = conditional.shouldRun(context);
            choices.put(node.id(), run);
        }
        return !run;
    }

    private static StepContext<?> buildContext(
            Object rootInput,
            Map<String, Object> outputs,
            Map<String, NodeExecution> nodes
    ) {
        Map<String, NodeExecutionStatus> statuses = new LinkedHashMap<>();
        for (Map.Entry<String, NodeExecution> entry : nodes.entrySet()) {
            statuses.put(entry.getKey(), entry.getValue().status());
        }
        return new StepContext<>(rootInput, outputs, statuses);
    }

    private static boolean isFatalForParent(NodeExecution execution) {
        if (execution == null) {
            return false;
        }
        NodeExecutionStatus status = execution.status();
        return status == NodeExecutionStatus.FAILED || status == NodeExecutionStatus.UNKNOWN;
    }

    private static void markSkipped(WorkflowNode node, Map<String, NodeExecution> nodes) {
        NodeExecution current = nodes.get(node.id());
        nodes.put(node.id(), current.skipped());
        for (WorkflowNode child : node.children()) {
            markSkipped(child, nodes);
        }
    }
}
