package io.workflow.domain.participant.contract;

import io.workflow.domain.core.status.WorkflowFailureClassification;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.status.WorkflowSignalOutcome;
import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

public record WorkflowTaskOutcomeMessage(
        String messageId,
        String executionId,
        String nodeId,
        String logicalOperationId,
        String attemptId,
        int attempt,
        WorkflowPhase phase,
        WorkflowSignalOutcome outcome,
        String payloadJson,
        int payloadVersion,
        String callerScope,
        WorkflowFailureClassification failureClassification,
        String errorCode,
        String errorMessage,
        Instant occurredAt
) implements Serializable {

    public WorkflowTaskOutcomeMessage {
        messageId = WorkflowPreconditions.requireNonBlank(messageId, "messageId");
        executionId = WorkflowPreconditions.requireNonBlank(executionId, "executionId");
        nodeId = WorkflowPreconditions.requireNonBlank(nodeId, "nodeId");
        logicalOperationId = WorkflowPreconditions.requireNonBlank(logicalOperationId, "logicalOperationId");
        attemptId = WorkflowPreconditions.requireNonBlank(attemptId, "attemptId");
        attempt = WorkflowPreconditions.requirePositive(attempt, "attempt");
        phase = Objects.requireNonNull(phase, "phase");
        outcome = Objects.requireNonNull(outcome, "outcome");
        payloadVersion = WorkflowPreconditions.requirePositive(payloadVersion, "payloadVersion");
        callerScope = WorkflowPreconditions.requireNonBlank(callerScope, "callerScope");
        failureClassification = Objects.requireNonNull(failureClassification, "failureClassification");
        if (outcome != WorkflowSignalOutcome.FAILED
                && failureClassification != WorkflowFailureClassification.UNCLASSIFIED) {
            throw new IllegalArgumentException("Only failed outcomes may carry a failure classification");
        }
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt");
    }
}
