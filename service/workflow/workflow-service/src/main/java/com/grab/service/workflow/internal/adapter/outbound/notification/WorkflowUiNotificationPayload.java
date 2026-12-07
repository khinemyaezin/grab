package com.grab.service.workflow.internal.adapter.outbound.notification;

public record WorkflowUiNotificationPayload(
        String producerId,
        String workflowId,
        String workflowName,
        String status,
        String idempotencyKey,
        String errorMessage,
        boolean partiallyApplied
) {
}
