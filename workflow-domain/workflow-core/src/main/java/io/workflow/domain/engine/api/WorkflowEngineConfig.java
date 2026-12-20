package io.workflow.domain.engine.api;

import io.workflow.domain.core.validation.WorkflowPreconditions;

public record WorkflowEngineConfig(int parallelLimit) {

    public static final int DEFAULT_PARALLEL_LIMIT = 8;

    public WorkflowEngineConfig {
        parallelLimit = WorkflowPreconditions.requirePositive(parallelLimit, "parallelLimit");
    }

    public static WorkflowEngineConfig defaults() {
        return new WorkflowEngineConfig(DEFAULT_PARALLEL_LIMIT);
    }

    public static WorkflowEngineConfig withParallelLimit(int parallelLimit) {
        return new WorkflowEngineConfig(parallelLimit);
    }
}
