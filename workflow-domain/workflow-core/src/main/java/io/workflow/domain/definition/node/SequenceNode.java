package io.workflow.domain.definition.node;

import io.workflow.domain.core.exception.WorkflowDefinitionException;
import io.workflow.domain.core.validation.WorkflowPreconditions;
import io.workflow.domain.definition.model.StepContext;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

public record SequenceNode<I>(
        String id,
        Class<I> inputType,
        Optional<Predicate<? super StepContext<I>>> condition,
        List<WorkflowNode> children
) implements WorkflowNode, ConditionalNode<I> {

    public SequenceNode {
        id = WorkflowPreconditions.requireNonBlank(id, "id");
        inputType = Objects.requireNonNull(inputType, "inputType");
        condition = condition == null ? Optional.empty() : condition;
        Objects.requireNonNull(children, "children");
        if (children.isEmpty()) {
            throw new WorkflowDefinitionException("SequenceNode requires at least one child");
        }
        children = List.copyOf(children);
    }

    @Override
    public Class<?> outputType() {
        return Void.class;
    }
}
