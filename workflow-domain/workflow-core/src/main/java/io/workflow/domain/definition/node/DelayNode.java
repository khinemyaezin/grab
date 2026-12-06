package io.workflow.domain.definition.node;

import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.core.validation.WorkflowPreconditions;
import io.workflow.domain.definition.model.StepContext;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

public record DelayNode<I>(
        String id,
        Class<I> inputType,
        Duration delay,
        Optional<Predicate<? super StepContext<I>>> condition
) implements WorkflowNode, ConditionalNode<I> {

    public DelayNode {
        id = WorkflowPreconditions.requireNonBlank(id, "id");
        inputType = Objects.requireNonNull(inputType, "inputType");
        delay = WorkflowPreconditions.requirePositive(delay, "delay");
        condition = condition == null ? Optional.empty() : condition;
    }

    @Override
    public Class<?> outputType() {
        return WorkflowUnit.class;
    }

    @Override
    public List<WorkflowNode> children() {
        return List.of();
    }
}
