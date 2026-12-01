package com.grab.service.contract.http.workflow;

public record WorkflowSignalHttpResponse(
        String executionId,
        String status,
        boolean duplicate
) {}
