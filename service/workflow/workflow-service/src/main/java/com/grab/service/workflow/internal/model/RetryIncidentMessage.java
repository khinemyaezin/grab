package com.grab.service.workflow.internal.model;

import com.grab.framework.id.Id;

public record RetryIncidentMessage(Id executionId, String callerScope, String reason) {
}
