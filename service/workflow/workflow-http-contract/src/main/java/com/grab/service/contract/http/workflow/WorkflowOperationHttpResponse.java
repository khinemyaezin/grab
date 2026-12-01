package com.grab.service.contract.http.workflow;

public record WorkflowOperationHttpResponse(
        String executionId,
        String status
) {}
