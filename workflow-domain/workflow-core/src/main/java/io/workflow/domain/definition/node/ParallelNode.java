package io.workflow.domain.definition.node;

import io.workflow.domain.core.exception.WorkflowDefinitionException;
import io.workflow.domain.core.validation.WorkflowPreconditions;
import io.workflow.domain.definition.model.StepContext;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

public record ParallelNode<I>(
        String id,
        Class<I> inputType,
        Optional<Predicate<? super StepContext<I>>> condition,
        List<WorkflowNode> branches
) implements WorkflowNode, ConditionalNode<I> {

    public ParallelNode {
        id = WorkflowPreconditions.requireNonBlank(id, "id");
        inputType = Objects.requireNonNull(inputType, "inputType");
        condition = condition == null ? Optional.empty() : condition;
        Objects.requireNonNull(branches, "branches");
        if (branches.isEmpty()) {
            throw new WorkflowDefinitionException("ParallelNode requires at least one branch");
        }
        branches = List.copyOf(branches);
    }

    @Override
    public Class<?> outputType() {
        return Void.class;
    }

    @Override
    public List<WorkflowNode> children() {
        return branches;
    }
}
