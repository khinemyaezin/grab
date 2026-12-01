package com.grab.service.contract.http.workflow;

public record StartWorkflowHttpRequest(
        String definitionName,
        int definitionVersion,
        int payloadVersion,
        String callerScope,
        String inputJson,
        String idempotencyKey
) {}
