package com.grab.service.workflow.internal.adapter.outbound.notification;

public record WorkflowTerminalDetails(
        String recipientId,
        boolean partiallyApplied
) {
}
