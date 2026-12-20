package io.workflow.domain.participant.receipt;

import io.workflow.domain.core.status.WorkflowFailureClassification;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.status.WorkflowSignalOutcome;
import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.time.Instant;
import java.util.Objects;

public record WorkflowStepReceipt(
        String logicalOperationId,
        String operation,
        WorkflowPhase phase,
        WorkflowSignalOutcome outcome,
        String payloadJson,
        WorkflowFailureClassification failureClassification,
        String errorCode,
        String errorMessage,
        Instant recordedAt
) {

    public WorkflowStepReceipt {
        logicalOperationId = WorkflowPreconditions.requireNonBlank(logicalOperationId, "logicalOperationId");
        operation = WorkflowPreconditions.requireNonBlank(operation, "operation");
        phase = Objects.requireNonNull(phase, "phase");
        outcome = Objects.requireNonNull(outcome, "outcome");
        failureClassification = Objects.requireNonNull(failureClassification, "failureClassification");
        recordedAt = Objects.requireNonNull(recordedAt, "recordedAt");
    }
}
