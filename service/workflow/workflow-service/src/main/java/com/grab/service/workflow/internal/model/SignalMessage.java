package com.grab.service.workflow.internal.model;

import com.grab.framework.id.Id;
import io.workflow.domain.core.status.WorkflowFailureClassification;
import io.workflow.domain.core.status.WorkflowPhase;

import java.time.Instant;
import java.util.Objects;

public record SignalMessage(
        String messageId,
        Id executionId,
        String nodeId,
        String logicalOperationId,
        String attemptId,
        int attempt,
        WorkflowPhase phase,
        SignalOutcome outcome,
        String payloadJson,
        int payloadVersion,
        String callerScope,
        WorkflowFailureClassification failureClassification,
        String errorCode,
        String errorMessage,
        Instant occurredAt
) {
    public SignalMessage {
        messageId = requireText(messageId, "messageId");
        executionId = Objects.requireNonNull(executionId, "executionId");
        nodeId = requireText(nodeId, "nodeId");
        logicalOperationId = requireText(logicalOperationId, "logicalOperationId");
        attemptId = requireText(attemptId, "attemptId");
        if (attempt < 1 || payloadVersion < 1) {
            throw new IllegalArgumentException("attempt and payloadVersion must be positive");
        }
        phase = Objects.requireNonNull(phase, "phase");
        outcome = Objects.requireNonNull(outcome, "outcome");
        callerScope = requireText(callerScope, "callerScope");
        failureClassification = Objects.requireNonNull(failureClassification, "failureClassification");
        if (outcome != SignalOutcome.FAILED
                && failureClassification != WorkflowFailureClassification.UNCLASSIFIED) {
            throw new IllegalArgumentException("Only failed outcomes may carry a failure classification");
        }
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt");
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }
}
