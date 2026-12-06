package io.workflow.domain.runtime.port;

import io.workflow.domain.core.status.ExecutionStatus;

public record RuntimeOperationResult(String executionId, ExecutionStatus status) {
}
