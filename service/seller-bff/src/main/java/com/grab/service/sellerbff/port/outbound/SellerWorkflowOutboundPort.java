package com.grab.service.sellerbff.port.outbound;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SellerWorkflowOutboundPort {

    StartWorkflowOutboundResult startWorkflow(StartWorkflowOutboundRequest request);

    Optional<WorkflowExecutionOutboundResult> findExecution(String executionId, String callerScope);

    List<WorkflowNodeOutboundResult> listNodes(String executionId, String callerScope);

    record StartWorkflowOutboundRequest(
            String definitionName,
            int definitionVersion,
            int payloadVersion,
            String callerScope,
            String inputJson,
            String idempotencyKey
    ) {}

    record StartWorkflowOutboundResult(
            String executionId,
            String definitionName,
            int definitionVersion,
            String status,
            Instant createdAt
    ) {}

    record WorkflowExecutionOutboundResult(
            String executionId,
            String definitionName,
            int definitionVersion,
            String status,
            Instant createdAt,
            Instant updatedAt,
            String resultJson,
            String errorMessage,
            String failureReason
    ) {}

    record WorkflowNodeOutboundResult(
            String nodeId,
            String status,
            int attempts,
            String errorMessage
    ) {}
}
