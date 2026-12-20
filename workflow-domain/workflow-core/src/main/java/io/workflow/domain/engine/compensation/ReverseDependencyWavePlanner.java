package io.workflow.domain.engine.compensation;

import io.workflow.domain.core.exception.WorkflowDefinitionException;
import io.workflow.domain.definition.model.CompensationDefinition;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.definition.node.TaskNode;
import io.workflow.domain.definition.node.WorkflowNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ReverseDependencyWavePlanner {

    public CompensationPlan plan(WorkflowDefinition<?, ?> definition, Set<String> completedNodeIds) {
        Set<String> completed = Set.copyOf(completedNodeIds);
        Map<String, TaskNode<?, ?, ?, ?>> compensable = new LinkedHashMap<>();
        for (WorkflowNode node : definition.nodes().values()) {
            if (node instanceof TaskNode<?, ?, ?, ?> task
                    && completed.contains(task.id())
                    && task.compensation().isPresent()) {
                compensable.put(task.id(), task);
            }
        }

        Map<String, Set<String>> blockers = new LinkedHashMap<>();
        for (TaskNode<?, ?, ?, ?> task : compensable.values()) {
            blockers.put(task.id(), new LinkedHashSet<>());
        }
        for (TaskNode<?, ?, ?, ?> task : compensable.values()) {
            CompensationDefinition<?, ?, ?> compensation = task.compensation().orElseThrow();
            for (String dependency : compensation.dependsOn()) {
                if (compensable.containsKey(dependency)) {
                    blockers.get(dependency).add(task.id());
                }
            }
        }

        List<List<CompensationAction>> waves = new ArrayList<>();
        Set<String> remaining = new LinkedHashSet<>(compensable.keySet());
        while (!remaining.isEmpty()) {
            List<CompensationAction> wave = new ArrayList<>();
            for (String nodeId : remaining) {
                Set<String> taskBlockers = blockers.get(nodeId);
                boolean blocked = remaining.stream().anyMatch(taskBlockers::contains);
                if (!blocked) {
                    TaskNode<?, ?, ?, ?> task = compensable.get(nodeId);
                    CompensationDefinition<?, ?, ?> compensation = task.compensation().orElseThrow();
                    CompensationAction action = new CompensationAction(
                            nodeId,
                            compensation.operation(),
                            compensation.timeout(),
                            compensation.retryPolicy()
                    );
                    wave.add(action);
                }
            }
            if (wave.isEmpty()) {
                throw new WorkflowDefinitionException("Compensation dependencies contain a cycle");
            }
            waves.add(List.copyOf(wave));
            for (CompensationAction action : wave) {
                remaining.remove(action.nodeId());
            }
        }
        return new CompensationPlan(waves);
    }
}
