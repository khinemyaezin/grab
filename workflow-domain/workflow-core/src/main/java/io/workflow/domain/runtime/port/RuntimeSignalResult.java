package io.workflow.domain.runtime.port;

import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.core.status.SignalDisposition;

public record RuntimeSignalResult(
        String executionId,
        ExecutionStatus status,
        boolean duplicate,
        SignalDisposition disposition
) {
}
