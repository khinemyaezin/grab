package io.workflow.domain.definition.node;

import io.workflow.domain.core.exception.WorkflowDefinitionException;
import io.workflow.domain.core.retry.RetryPolicy;
import io.workflow.domain.core.validation.WorkflowPreconditions;
import io.workflow.domain.definition.model.CompensationDefinition;
import io.workflow.domain.definition.model.CompensationSpec;
import io.workflow.domain.definition.model.StepContext;
import io.workflow.domain.definition.model.TaskCompensationMode;
import io.workflow.domain.definition.model.TaskEffect;

import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

public record TaskNode<I, Q, R, C>(
        String id,
        Class<I> workflowInputType,
        Class<Q> inputType,
        Class<R> outputType,
        String operation,
        Duration timeout,
        RetryPolicy retryPolicy,
        TaskEffect effect,
        CompensationSpec<Q, R, C> compensationSpec,
        Optional<Predicate<? super StepContext<I>>> condition,
        Function<? super StepContext<I>, ? extends Q> requestMapper
) implements WorkflowNode, ConditionalNode<I> {

    public TaskNode {
        id = WorkflowPreconditions.requireNonBlank(id, "id");
        workflowInputType = Objects.requireNonNull(workflowInputType, "workflowInputType");
        inputType = Objects.requireNonNull(inputType, "inputType");
        outputType = Objects.requireNonNull(outputType, "outputType");
        operation = WorkflowPreconditions.requireNonBlank(operation, "operation");
        timeout = WorkflowPreconditions.requirePositive(timeout, "timeout");
        retryPolicy = Objects.requireNonNull(retryPolicy, "retryPolicy");
        effect = Objects.requireNonNull(effect, "effect");
        compensationSpec = Objects.requireNonNull(compensationSpec, "compensationSpec");
        condition = condition == null ? Optional.empty() : condition;
        requestMapper = Objects.requireNonNull(requestMapper, "requestMapper");
        validateEffectCompatibility(effect, compensationSpec);
    }

    public TaskCompensationMode compensationMode() {
        return compensationSpec.mode();
    }

    public Optional<CompensationDefinition<Q, R, C>> compensation() {
        return compensationSpec.definition();
    }

    public Optional<String> subsumedByNodeId() {
        return compensationSpec.subsumedByNodeId();
    }

    @SuppressWarnings("unchecked")
    public Q request(StepContext<?> context) {
        Objects.requireNonNull(context, "context");
        StepContext<I> typedContext = (StepContext<I>) context;
        Q mapped = requestMapper.apply(typedContext);
        Objects.requireNonNull(mapped, "Task request mapper returned null");
        return inputType.cast(mapped);
    }

    @Override
    public List<WorkflowNode> children() {
        return List.of();
    }

    public Set<String> referencedNodeIds() {
        Set<String> references = new LinkedHashSet<>();
        compensation().ifPresent(def -> references.addAll(def.dependsOn()));
        subsumedByNodeId().ifPresent(references::add);
        return Set.copyOf(references);
    }

    private static void validateEffectCompatibility(TaskEffect effect, CompensationSpec<?, ?, ?> spec) {
        if (effect == TaskEffect.READ_ONLY && spec.mode() != TaskCompensationMode.READ_ONLY) {
            throw new WorkflowDefinitionException("Read-only task must use READ_ONLY compensation spec");
        }
        if (effect == TaskEffect.MUTATING && spec.mode() == TaskCompensationMode.READ_ONLY) {
            throw new WorkflowDefinitionException("Mutating task cannot use READ_ONLY compensation spec");
        }
    }
}
