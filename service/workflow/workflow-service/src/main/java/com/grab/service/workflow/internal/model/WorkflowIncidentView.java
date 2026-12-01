package com.grab.service.workflow.internal.model;

import com.grab.framework.id.Id;

import java.time.Instant;

public record WorkflowIncidentView(
        Id executionId,
        String definitionName,
        String nodeId,
        String status,
        String reason,
        Instant occurredAt
) {
}
