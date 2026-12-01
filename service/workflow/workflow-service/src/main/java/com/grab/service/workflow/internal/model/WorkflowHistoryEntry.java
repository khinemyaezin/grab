package com.grab.service.workflow.internal.model;

import com.grab.framework.id.Id;

import java.time.Instant;

public record WorkflowHistoryEntry(
        Id executionId,
        long sequenceNumber,
        String nodeId,
        String eventType,
        Instant occurredAt
) {
}
