package com.grab.service.workflow.internal.model;

import com.grab.framework.id.Id;

public record OperationResult(Id executionId, String status) {
}
