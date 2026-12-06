package io.workflow.domain.engine.message;

import io.workflow.domain.core.status.WorkflowFailureClassification;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.status.WorkflowSignalOutcome;
import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.time.Instant;
import java.util.Objects;

public record WorkflowSignal(
        String messageId,
        String executionId,
        String nodeId,
        String logicalOperationId,
        String attemptId,
        int attempt,
        WorkflowPhase phase,
        WorkflowSignalOutcome outcome,
        Object payload,
        WorkflowFailureClassification failureClassification,
        String errorCode,
        String error,
        int payloadVersion,
        Instant occurredAt
) {

    public WorkflowSignal {
        messageId = WorkflowPreconditions.requireNonBlank(messageId, "messageId");
        executionId = WorkflowPreconditions.requireNonBlank(executionId, "executionId");
        nodeId = WorkflowPreconditions.requireNonBlank(nodeId, "nodeId");
        logicalOperationId = WorkflowPreconditions.requireNonBlank(logicalOperationId, "logicalOperationId");
        attemptId = WorkflowPreconditions.requireNonBlank(attemptId, "attemptId");
        attempt = WorkflowPreconditions.requirePositive(attempt, "attempt");
        phase = Objects.requireNonNull(phase, "phase");
        outcome = Objects.requireNonNull(outcome, "outcome");
        failureClassification = Objects.requireNonNull(failureClassification, "failureClassification");
        if (outcome != WorkflowSignalOutcome.FAILED
                && failureClassification != WorkflowFailureClassification.UNCLASSIFIED) {
            throw new IllegalArgumentException("Only failed signals may carry a failure classification");
        }
        payloadVersion = WorkflowPreconditions.requirePositive(payloadVersion, "payloadVersion");
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt");
    }
}
