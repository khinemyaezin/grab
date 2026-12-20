package io.workflow.domain.engine.message;

import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.util.Objects;

public record WorkflowDispatch(
        String callerScope,
        String definitionName,
        int definitionVersion,
        int payloadVersion,
        String nodeId,
        String operation,
        String logicalOperationId,
        String attemptId,
        int attempt,
        WorkflowPhase phase,
        Object input
) {

    public WorkflowDispatch {
        callerScope = WorkflowPreconditions.requireNonBlank(callerScope, "callerScope");
        definitionName = WorkflowPreconditions.requireNonBlank(definitionName, "definitionName");
        definitionVersion = WorkflowPreconditions.requirePositive(definitionVersion, "definitionVersion");
        payloadVersion = WorkflowPreconditions.requirePositive(payloadVersion, "payloadVersion");
        nodeId = WorkflowPreconditions.requireNonBlank(nodeId, "nodeId");
        operation = WorkflowPreconditions.requireNonBlank(operation, "operation");
        logicalOperationId = WorkflowPreconditions.requireNonBlank(logicalOperationId, "logicalOperationId");
        attemptId = WorkflowPreconditions.requireNonBlank(attemptId, "attemptId");
        attempt = WorkflowPreconditions.requirePositive(attempt, "attempt");
        phase = Objects.requireNonNull(phase, "phase");
        input = Objects.requireNonNull(input, "input");
    }
}
