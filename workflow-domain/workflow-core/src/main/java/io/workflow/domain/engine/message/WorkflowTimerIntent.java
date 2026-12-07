package io.workflow.domain.engine.message;

import io.workflow.domain.core.status.TimerPurpose;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.time.Instant;
import java.util.Objects;

public record WorkflowTimerIntent(
        String nodeId,
        String logicalOperationId,
        TimerPurpose purpose,
        int generation,
        Instant dueAt,
        WorkflowPhase phase
) {

    public WorkflowTimerIntent {
        nodeId = WorkflowPreconditions.requireNonBlank(nodeId, "nodeId");
        logicalOperationId = WorkflowPreconditions.requireNonBlank(logicalOperationId, "logicalOperationId");
        purpose = Objects.requireNonNull(purpose, "purpose");
        generation = WorkflowPreconditions.requirePositive(generation, "generation");
        dueAt = Objects.requireNonNull(dueAt, "dueAt");
        phase = Objects.requireNonNull(phase, "phase");
    }
}
