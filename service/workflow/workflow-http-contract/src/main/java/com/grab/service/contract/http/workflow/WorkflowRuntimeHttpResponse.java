package com.grab.service.contract.http.workflow;

import java.time.Instant;

public record WorkflowRuntimeHttpResponse(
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
