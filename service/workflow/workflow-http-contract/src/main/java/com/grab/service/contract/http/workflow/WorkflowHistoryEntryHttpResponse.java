package com.grab.service.contract.http.workflow;

import java.time.Instant;

public record WorkflowHistoryEntryHttpResponse(
        String executionId,
        long sequenceNumber,
        String nodeId,
        String eventType,
        Instant occurredAt
) {}
