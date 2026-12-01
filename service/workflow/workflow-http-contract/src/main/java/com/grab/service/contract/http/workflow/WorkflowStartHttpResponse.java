package com.grab.service.contract.http.workflow;

import java.time.Instant;

public record WorkflowStartHttpResponse(
        String executionId,
        String definitionName,
        int definitionVersion,
        String status,
        Instant startedAt
) {}
