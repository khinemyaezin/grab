package com.grab.service.workflow.internal.model;

public record StartMessage(
        String definitionName,
        int definitionVersion,
        int payloadVersion,
        String callerScope,
        String inputJson,
        String idempotencyKey
) {
}
