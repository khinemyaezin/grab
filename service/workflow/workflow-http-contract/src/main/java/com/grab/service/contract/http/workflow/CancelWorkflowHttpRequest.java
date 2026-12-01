package com.grab.service.contract.http.workflow;

public record CancelWorkflowHttpRequest(
        String callerScope,
        String reason
) {}
