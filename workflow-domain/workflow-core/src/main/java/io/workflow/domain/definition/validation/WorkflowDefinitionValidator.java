package io.workflow.domain.definition.validation;

import io.workflow.domain.core.exception.WorkflowDefinitionException;
import io.workflow.domain.core.validation.WorkflowPreconditions;
import io.workflow.domain.definition.model.CompensationDefinition;
import io.workflow.domain.definition.node.ConditionalNode;
import io.workflow.domain.definition.node.TaskNode;
import io.workflow.domain.definition.node.WorkflowNode;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class WorkflowDefinitionValidator {

    public static final String COMPENSATION_PREFIX = "comp:";

    private WorkflowDefinitionValidator() {
    }

    public static Map<String, WorkflowNode> validateAndIndex(
            Class<?> inputType,
            Class<?> outputType,
            WorkflowNode root,
            String outputNodeId
    ) {
        Map<String, WorkflowNode> discovered = new LinkedHashMap<>();
        collectUniqueNodes(root, discovered);
        Map<String, WorkflowNode> nodes = Collections.unmodifiableMap(discovered);
        validateReservedPrefix(nodes);
        validateTypes(inputType, outputType, root, outputNodeId, nodes);
        validateOutputReachability(root, outputNodeId);
        validateTaskReferences(nodes);
        validateCompensationAcyclicity(nodes);
        return nodes;
    }

    private static void collectUniqueNodes(WorkflowNode node, Map<String, WorkflowNode> discovered) {
        WorkflowPreconditions.requireNonBlank(node.id(), "node ID");
        WorkflowNode previous = discovered.put(node.id(), node);
        if (previous != null) {
            throw new WorkflowDefinitionException("duplicate node ID: " + node.id());
        }
        for (WorkflowNode child : node.children()) {
            collectUniqueNodes(child, discovered);
        }
    }

    private static void validateReservedPrefix(Map<String, WorkflowNode> nodes) {
        for (WorkflowNode node : nodes.values()) {
            if (node.id().startsWith(COMPENSATION_PREFIX)) {
                throw new WorkflowDefinitionException(
                        "Node ID uses the reserved compensation prefix: " + node.id()
                );
            }
        }
    }

    private static void validateTypes(
            Class<?> inputType,
            Class<?> outputType,
            WorkflowNode root,
            String outputNodeId,
            Map<String, WorkflowNode> nodes
    ) {
        WorkflowNode outputNode = nodes.get(outputNodeId);
        if (outputNode == null) {
            throw new WorkflowDefinitionException(
                    "outputNodeId must reference a node in the workflow: " + outputNodeId
            );
        }
        if (!outputType.isAssignableFrom(outputNode.outputType())) {
            throw new WorkflowDefinitionException(
                    "output node type " + outputNode.outputType().getName()
                            + " is not assignable to " + outputType.getName()
            );
        }
        if (!root.inputType().isAssignableFrom(inputType)) {
            throw new WorkflowDefinitionException(
                    "root input type " + root.inputType().getName()
                            + " is not assignable to " + inputType.getName()
            );
        }
    }

    private static void validateOutputReachability(WorkflowNode root, String outputNodeId) {
        boolean reachable = containsOnEverySuccessfulPath(root, outputNodeId);
        if (!reachable) {
            throw new WorkflowDefinitionException(
                    "output node must execute on every successful path: " + outputNodeId
            );
        }
    }

    private static boolean containsOnEverySuccessfulPath(WorkflowNode node, String targetId) {
        if (node.id().equals(targetId)) {
            return true;
        }
        if (!node.children().isEmpty()) {
            if (node instanceof ConditionalNode<?> conditional && conditional.hasCondition()) {
                return false;
            }
            for (WorkflowNode child : node.children()) {
                if (containsOnEverySuccessfulPath(child, targetId)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void validateTaskReferences(Map<String, WorkflowNode> nodes) {
        for (WorkflowNode node : nodes.values()) {
            if (!(node instanceof TaskNode<?, ?, ?, ?> task)) {
                continue;
            }
            for (String reference : task.referencedNodeIds()) {
                WorkflowNode referenced = nodes.get(reference);
                if (referenced == null) {
                    throw new WorkflowDefinitionException(
                            "node '" + task.id() + "' references unknown node '" + reference + "'"
                    );
                }
                boolean validCompensable = referenced instanceof TaskNode<?, ?, ?, ?> dependencyTask
                        && dependencyTask.compensation().isPresent();
                boolean selfReference = task.id().equals(reference);
                if (task.compensation().isPresent() && (!validCompensable || selfReference)) {
                    throw new WorkflowDefinitionException(
                            "compensation dependency must reference a distinct compensable task: " + reference
                    );
                }
                Optional<String> subsumedParent = task.subsumedByNodeId();
                if (subsumedParent.isPresent() && (!validCompensable || selfReference)) {
                    throw new WorkflowDefinitionException(
                            "subsumed task parent must reference a distinct compensable task: " + reference
                    );
                }
            }
        }
    }

    private static void validateCompensationAcyclicity(Map<String, WorkflowNode> nodes) {
        Map<String, Set<String>> graph = new LinkedHashMap<>();
        for (WorkflowNode node : nodes.values()) {
            if (node instanceof TaskNode<?, ?, ?, ?> task && task.compensation().isPresent()) {
                CompensationDefinition<?, ?, ?> compensation = task.compensation().orElseThrow();
                graph.put(task.id(), Set.copyOf(compensation.dependsOn()));
            }
        }
        Set<String> visiting = new HashSet<>();
        Set<String> visited = new HashSet<>();
        for (String nodeId : graph.keySet()) {
            visit(nodeId, graph, visiting, visited);
        }
    }

    private static void visit(
            String nodeId,
            Map<String, Set<String>> graph,
            Set<String> visiting,
            Set<String> visited
    ) {
        if (visited.contains(nodeId)) {
            return;
        }
        if (!visiting.add(nodeId)) {
            throw new WorkflowDefinitionException("Compensation dependencies contain a cycle");
        }
        for (String dependency : graph.getOrDefault(nodeId, Set.of())) {
            if (graph.containsKey(dependency)) {
                visit(dependency, graph, visiting, visited);
            }
        }
        visiting.remove(nodeId);
        visited.add(nodeId);
    }
}
