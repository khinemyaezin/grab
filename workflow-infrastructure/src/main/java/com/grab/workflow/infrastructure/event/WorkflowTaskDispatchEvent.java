package com.grab.workflow.infrastructure.event;

import com.grab.framework.domain.Event;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.participant.contract.WorkflowTaskDispatchMessage;

public record WorkflowTaskDispatchEvent(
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
) implements Event {

    public static WorkflowTaskDispatchEvent fromMessage(WorkflowTaskDispatchMessage message) {
        return new WorkflowTaskDispatchEvent(
                message.callerScope(),
                message.definitionName(),
                message.definitionVersion(),
                message.payloadVersion(),
                message.executionId(),
                message.nodeId(),
                message.operation(),
                message.logicalOperationId(),
                message.attemptId(),
                message.attempt(),
                message.phase(),
                message.payloadJson()
        );
    }

    public WorkflowTaskDispatchMessage toMessage() {
        return new WorkflowTaskDispatchMessage(
                callerScope,
                definitionName,
                definitionVersion,
                payloadVersion,
                executionId,
                nodeId,
                operation,
                logicalOperationId,
                attemptId,
                attempt,
                phase,
                payloadJson
        );
    }
}
