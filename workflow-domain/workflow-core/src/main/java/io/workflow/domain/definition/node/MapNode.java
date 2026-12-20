package io.workflow.domain.definition.node;

import io.workflow.domain.core.validation.WorkflowPreconditions;
import io.workflow.domain.definition.model.StepContext;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public record MapNode<I, O>(
        String id,
        Class<I> inputType,
        Class<O> outputType,
        Function<? super StepContext<I>, ? extends O> mapper
) implements WorkflowNode {

    public MapNode {
        id = WorkflowPreconditions.requireNonBlank(id, "id");
        inputType = Objects.requireNonNull(inputType, "inputType");
        outputType = Objects.requireNonNull(outputType, "outputType");
        mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @SuppressWarnings("unchecked")
    public O apply(StepContext<?> context) {
        Objects.requireNonNull(context, "context");
        StepContext<I> typedContext = (StepContext<I>) context;
        O result = mapper.apply(typedContext);
        Objects.requireNonNull(result, "MapNode mapper returned null");
        return outputType.cast(result);
    }

    @Override
    public List<WorkflowNode> children() {
        return List.of();
    }
}
