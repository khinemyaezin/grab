package io.workflow.domain.participant.handler;

import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.util.Objects;

public record StepCall(
        String callerScope,
        String executionId,
        String nodeId,
        String logicalOperationId,
        String attemptId,
        int attempt,
        WorkflowPhase phase,
        String definitionName,
        int definitionVersion,
        int payloadVersion
) {

    public StepCall {
        callerScope = WorkflowPreconditions.requireNonBlank(callerScope, "callerScope");
        executionId = WorkflowPreconditions.requireNonBlank(executionId, "executionId");
        nodeId = WorkflowPreconditions.requireNonBlank(nodeId, "nodeId");
        logicalOperationId = WorkflowPreconditions.requireNonBlank(logicalOperationId, "logicalOperationId");
        attemptId = WorkflowPreconditions.requireNonBlank(attemptId, "attemptId");
        attempt = WorkflowPreconditions.requirePositive(attempt, "attempt");
        phase = Objects.requireNonNull(phase, "phase");
        definitionName = WorkflowPreconditions.requireNonBlank(definitionName, "definitionName");
        definitionVersion = WorkflowPreconditions.requirePositive(definitionVersion, "definitionVersion");
        payloadVersion = WorkflowPreconditions.requirePositive(payloadVersion, "payloadVersion");
    }
}
