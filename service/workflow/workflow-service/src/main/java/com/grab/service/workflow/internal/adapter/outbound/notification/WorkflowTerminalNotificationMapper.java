package com.grab.service.workflow.internal.adapter.outbound.notification;

import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.core.status.NodeExecutionStatus;
import io.workflow.domain.definition.validation.WorkflowDefinitionValidator;
import io.workflow.domain.engine.state.NodeExecution;
import io.workflow.domain.engine.state.WorkflowExecutionState;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public interface WorkflowTerminalNotificationMapper<I> {

    String workflowName();

    Class<I> inputType();

    WorkflowTerminalDetails map(WorkflowExecutionState state, I input);

    default Optional<WorkflowTerminalDetails> fromState(WorkflowExecutionState state) {
        Objects.requireNonNull(state, "state is required");
        Object input = state.input();
        Class<I> expectedType = inputType();
        if (!expectedType.isInstance(input)) {
            return Optional.empty();
        }
        I typedInput = expectedType.cast(input);
        WorkflowTerminalDetails details = map(state, typedInput);
        return Optional.ofNullable(details);
    }

    static boolean hasUncompensatedSucceededNodes(WorkflowExecutionState state) {
        Objects.requireNonNull(state, "state is required");
        ExecutionStatus status = state.status();
        if (status == ExecutionStatus.COMPLETED) {
            return false;
        }
        Map<String, NodeExecution> nodes = state.nodes();
        Map<String, NodeExecution> compensationNodes = state.compensationNodes();
        Set<Map.Entry<String, NodeExecution>> entries = nodes.entrySet();
        for (Map.Entry<String, NodeExecution> entry : entries) {
            NodeExecution nodeExecution = entry.getValue();
            if (nodeExecution.status() != NodeExecutionStatus.SUCCEEDED) {
                continue;
            }
            String nodeId = entry.getKey();
            String compensationNodeId = WorkflowDefinitionValidator.COMPENSATION_PREFIX + nodeId;
            NodeExecution compensation = compensationNodes.get(compensationNodeId);
            if (compensation == null || compensation.status() != NodeExecutionStatus.COMPENSATED) {
                return true;
            }
        }
        return false;
    }
}
