package io.workflow.domain.engine.state;

import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public record WorkflowExecutionState(
        String executionId,
        String workflowName,
        int definitionVersion,
        String callerScope,
        int payloadVersion,
        ExecutionStatus status,
        Object input,
        Map<String, NodeExecution> nodes,
        Map<String, NodeExecution> compensationNodes,
        Map<String, Object> outputs,
        Map<String, Boolean> choices,
        Set<String> acceptedSignals,
        String failureReason,
        Object result
) {

    public WorkflowExecutionState {
        executionId = WorkflowPreconditions.requireNonBlank(executionId, "executionId");
        workflowName = WorkflowPreconditions.requireNonBlank(workflowName, "workflowName");
        definitionVersion = WorkflowPreconditions.requirePositive(definitionVersion, "definitionVersion");
        callerScope = WorkflowPreconditions.requireNonBlank(callerScope, "callerScope");
        payloadVersion = WorkflowPreconditions.requirePositive(payloadVersion, "payloadVersion");
        status = Objects.requireNonNull(status, "status");
        input = Objects.requireNonNull(input, "input");
        nodes = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(nodes, "nodes")));
        compensationNodes = Collections.unmodifiableMap(
                new LinkedHashMap<>(Objects.requireNonNull(compensationNodes, "compensationNodes"))
        );
        outputs = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(outputs, "outputs")));
        choices = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(choices, "choices")));
        acceptedSignals = Collections.unmodifiableSet(
                new LinkedHashSet<>(Objects.requireNonNull(acceptedSignals, "acceptedSignals"))
        );
    }

    public NodeExecution node(String nodeId) {
        NodeExecution execution = nodes.get(nodeId);
        if (execution == null) {
            throw new IllegalArgumentException("Unknown workflow node: " + nodeId);
        }
        return execution;
    }
}
