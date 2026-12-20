package io.workflow.domain.definition.model;

import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.util.Objects;

public record WorkflowOperation<Q, R>(String name, Class<Q> requestType, Class<R> resultType, TaskEffect effect) {

    public WorkflowOperation {
        name = WorkflowPreconditions.requireNonBlank(name, "name");
        requestType = Objects.requireNonNull(requestType, "requestType");
        resultType = Objects.requireNonNull(resultType, "resultType");
        effect = Objects.requireNonNull(effect, "effect");
    }

    public static <Q, R> WorkflowOperation<Q, R> mutation(String name, Class<Q> requestType, Class<R> resultType) {
        return new WorkflowOperation<>(name, requestType, resultType, TaskEffect.MUTATING);
    }

    public static <Q, R> WorkflowOperation<Q, R> assertion(String name, Class<Q> requestType, Class<R> resultType) {
        return new WorkflowOperation<>(name, requestType, resultType, TaskEffect.READ_ONLY);
    }
}
