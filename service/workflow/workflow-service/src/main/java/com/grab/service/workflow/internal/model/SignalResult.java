package com.grab.service.workflow.internal.model;

import com.grab.framework.id.Id;

public record SignalResult(Id executionId, String status, boolean duplicate) {
}
