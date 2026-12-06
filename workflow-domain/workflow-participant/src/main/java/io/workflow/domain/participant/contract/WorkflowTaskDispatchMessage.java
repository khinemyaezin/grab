package io.workflow.domain.participant.contract;

import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.io.Serializable;
import java.util.Objects;

public record WorkflowTaskDispatchMessage(
        String callerScope,
        String definitionName,
        int definitionVersion,
        int payloadVersion,
        String executionId,
        String nodeId,
        String operation,
        String logicalOperationId,
        String attemptId,
        int attempt,
        WorkflowPhase phase,
        String payloadJson
) implements Serializable {

    public WorkflowTaskDispatchMessage {
        callerScope = WorkflowPreconditions.requireNonBlank(callerScope, "callerScope");
        definitionName = WorkflowPreconditions.requireNonBlank(definitionName, "definitionName");
        definitionVersion = WorkflowPreconditions.requirePositive(definitionVersion, "definitionVersion");
        payloadVersion = WorkflowPreconditions.requirePositive(payloadVersion, "payloadVersion");
        executionId = WorkflowPreconditions.requireNonBlank(executionId, "executionId");
        nodeId = WorkflowPreconditions.requireNonBlank(nodeId, "nodeId");
        operation = WorkflowPreconditions.requireNonBlank(operation, "operation");
        logicalOperationId = WorkflowPreconditions.requireNonBlank(logicalOperationId, "logicalOperationId");
        attemptId = WorkflowPreconditions.requireNonBlank(attemptId, "attemptId");
        attempt = WorkflowPreconditions.requirePositive(attempt, "attempt");
        phase = Objects.requireNonNull(phase, "phase");
        payloadJson = WorkflowPreconditions.requireNonBlank(payloadJson, "payloadJson");
    }
}
