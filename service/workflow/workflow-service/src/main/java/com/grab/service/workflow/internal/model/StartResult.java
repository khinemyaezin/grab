package com.grab.service.workflow.internal.model;

import com.grab.framework.id.Id;

import java.time.Instant;

public record StartResult(
        Id executionId,
        String definitionName,
        int definitionVersion,
        String status,
        Instant startedAt
) {
}
