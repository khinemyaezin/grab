package io.workflow.domain.runtime.spi.receipt;

import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.status.WorkflowSignalOutcome;
import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.time.Instant;
import java.util.Objects;

public record WorkflowSignalReceipt(
        String messageId,
        String executionId,
        String nodeId,
        String logicalOperationId,
        String attemptId,
        int attempt,
        WorkflowPhase phase,
        int payloadVersion,
        WorkflowSignalOutcome outcome,
        WorkflowSignalReceiptStatus status,
        Instant receivedAt,
        Instant processedAt
) {

    public WorkflowSignalReceipt {
        messageId = WorkflowPreconditions.requireNonBlank(messageId, "messageId");
        executionId = WorkflowPreconditions.requireNonBlank(executionId, "executionId");
        nodeId = WorkflowPreconditions.requireNonBlank(nodeId, "nodeId");
        logicalOperationId = WorkflowPreconditions.requireNonBlank(logicalOperationId, "logicalOperationId");
        attemptId = WorkflowPreconditions.requireNonBlank(attemptId, "attemptId");
        attempt = WorkflowPreconditions.requirePositive(attempt, "attempt");
        phase = Objects.requireNonNull(phase, "phase");
        payloadVersion = WorkflowPreconditions.requirePositive(payloadVersion, "payloadVersion");
        outcome = Objects.requireNonNull(outcome, "outcome");
        status = Objects.requireNonNull(status, "status");
        receivedAt = Objects.requireNonNull(receivedAt, "receivedAt");
    }
}
