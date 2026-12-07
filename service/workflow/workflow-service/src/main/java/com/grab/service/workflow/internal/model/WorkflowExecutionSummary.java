package com.grab.service.workflow.internal.model;

import com.grab.framework.id.Id;

import java.time.Instant;

public record WorkflowExecutionSummary(
        Id executionId,
        String definitionName,
        int definitionVersion,
        String status,
        Instant createdAt,
        Instant updatedAt,
        String resultJson,
        String errorMessage,
        String failureReason
) {
}
