package com.grab.service.contract.http.workflow;

import java.time.Instant;

public record WorkflowIncidentHttpResponse(
        String executionId,
        String definitionName,
        String nodeId,
        String status,
        String reason,
        Instant occurredAt
) {}
