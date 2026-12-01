package com.grab.service.contract.http.workflow;

public record RetryIncidentHttpRequest(
        String callerScope,
        String reason
) {}
