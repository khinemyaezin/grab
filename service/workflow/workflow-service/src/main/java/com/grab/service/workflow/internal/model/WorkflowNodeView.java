package com.grab.service.workflow.internal.model;

import com.grab.framework.id.Id;

import java.time.Instant;

public record WorkflowNodeView(
        Id executionId,
        String nodeId,
        String branchId,
        String status,
        int attempts,
        Instant deadlineAt,
        Instant retryAt,
        String errorMessage
) {
}
