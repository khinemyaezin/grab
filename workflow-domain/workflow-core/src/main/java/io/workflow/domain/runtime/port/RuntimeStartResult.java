package io.workflow.domain.runtime.port;

import io.workflow.domain.runtime.spi.persistence.WorkflowStoredExecution;

public record RuntimeStartResult(WorkflowStoredExecution execution, boolean duplicate) {
}
