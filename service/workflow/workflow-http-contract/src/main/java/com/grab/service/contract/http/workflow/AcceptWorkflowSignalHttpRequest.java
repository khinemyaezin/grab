package com.grab.service.contract.http.workflow;

import java.time.Instant;

public record AcceptWorkflowSignalHttpRequest(
        String messageId,
        String executionId,
        String nodeId,
        String logicalOperationId,
        String attemptId,
        int attempt,
        String phase,
        String outcome,
        String payloadJson,
        int payloadVersion,
        String callerScope,
        String failureClassification,
        String errorCode,
        String errorMessage,
        Instant occurredAt
) {}
