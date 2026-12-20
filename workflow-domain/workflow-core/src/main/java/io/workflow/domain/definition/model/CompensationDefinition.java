package io.workflow.domain.definition.model;

import io.workflow.domain.core.retry.RetryPolicy;
import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;

public record CompensationDefinition<Q, R, C>(
        String operation,
        Class<Q> forwardRequestType,
        Class<R> forwardResultType,
        Class<C> inputType,
        BiFunction<? super Q, ? super R, ? extends C> inputMapper,
        List<String> dependsOn,
        Duration timeout,
        RetryPolicy retryPolicy
) {

    public CompensationDefinition {
        operation = WorkflowPreconditions.requireNonBlank(operation, "operation");
        forwardRequestType = Objects.requireNonNull(forwardRequestType, "forwardRequestType");
        forwardResultType = Objects.requireNonNull(forwardResultType, "forwardResultType");
        inputType = Objects.requireNonNull(inputType, "inputType");
        inputMapper = Objects.requireNonNull(inputMapper, "inputMapper");
        dependsOn = List.copyOf(Objects.requireNonNull(dependsOn, "dependsOn"));
        boolean hasBlank = dependsOn.stream().anyMatch(value -> value == null || value.isBlank());
        if (hasBlank) {
            throw new IllegalArgumentException("dependsOn must contain non-blank node IDs");
        }
        timeout = WorkflowPreconditions.requirePositive(timeout, "timeout");
        retryPolicy = Objects.requireNonNull(retryPolicy, "retryPolicy");
    }

    public C buildInput(Object forwardRequest, Object forwardResult) {
        Q typedRequest = forwardRequestType.cast(forwardRequest);
        R typedResult = forwardResultType.cast(forwardResult);
        C mapped = inputMapper.apply(typedRequest, typedResult);
        Objects.requireNonNull(mapped, "Compensation input mapper returned null");
        return inputType.cast(mapped);
    }
}
