package io.workflow.domain.definition.node;

import io.workflow.domain.core.validation.WorkflowPreconditions;
import io.workflow.domain.definition.model.StepContext;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

public record WaitForSignalNode<I, P>(
        String id,
        Class<I> inputType,
        String signalType,
        Class<P> payloadType,
        Duration timeout,
        Optional<Predicate<? super StepContext<I>>> condition
) implements WorkflowNode, ConditionalNode<I> {

    public WaitForSignalNode {
        id = WorkflowPreconditions.requireNonBlank(id, "id");
        inputType = Objects.requireNonNull(inputType, "inputType");
        signalType = WorkflowPreconditions.requireNonBlank(signalType, "signalType");
        payloadType = Objects.requireNonNull(payloadType, "payloadType");
        timeout = WorkflowPreconditions.requirePositive(timeout, "timeout");
        condition = condition == null ? Optional.empty() : condition;
    }

    @Override
    public Class<?> outputType() {
        return payloadType;
    }

    @Override
    public List<WorkflowNode> children() {
        return List.of();
    }
}
