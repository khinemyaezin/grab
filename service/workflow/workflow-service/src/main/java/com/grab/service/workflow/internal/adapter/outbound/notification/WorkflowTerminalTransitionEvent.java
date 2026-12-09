package com.grab.service.workflow.internal.adapter.outbound.notification;

import io.workflow.domain.core.status.ExecutionStatus;

public record WorkflowTerminalTransitionEvent(
        String executionId,
        String workflowName,
        ExecutionStatus status,
        String recipientId,
        String scopeId,
        String idempotencyKey,
        String errorMessage,
        boolean partiallyApplied
) {
}
