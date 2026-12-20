package com.grab.workflow.infrastructure.event;

import com.grab.framework.domain.Event;
import io.workflow.domain.core.status.WorkflowFailureClassification;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.status.WorkflowSignalOutcome;
import io.workflow.domain.participant.contract.WorkflowTaskOutcomeMessage;

import java.time.Instant;

public record WorkflowTaskOutcomeEvent(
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
) implements Event {

    public static WorkflowTaskOutcomeEvent fromMessage(WorkflowTaskOutcomeMessage message) {
        return new WorkflowTaskOutcomeEvent(
                message.messageId(),
                message.executionId(),
                message.nodeId(),
                message.logicalOperationId(),
                message.attemptId(),
                message.attempt(),
                message.phase(),
                message.outcome(),
                message.payloadJson(),
                message.payloadVersion(),
                message.callerScope(),
                message.failureClassification(),
                message.errorCode(),
                message.errorMessage(),
                message.occurredAt()
        );
    }

    public WorkflowTaskOutcomeMessage toMessage() {
        return new WorkflowTaskOutcomeMessage(
                messageId,
                executionId,
                nodeId,
                logicalOperationId,
                attemptId,
                attempt,
                phase,
                outcome,
                payloadJson,
                payloadVersion,
                callerScope,
                failureClassification,
                errorCode,
                errorMessage,
                occurredAt
        );
    }
}
