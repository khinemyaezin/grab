package com.grab.service.contract.http.workflow;

import java.time.Instant;

public record WorkflowNodeHttpResponse(
        String executionId,
        String nodeId,
        String branchId,
        String status,
        int attempts,
        Instant deadlineAt,
        Instant retryAt,
        String errorMessage
) {}
