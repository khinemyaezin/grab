package io.workflow.domain.definition.dsl;

import io.workflow.domain.core.exception.WorkflowDefinitionException;
import io.workflow.domain.core.retry.RetryPolicy;
import io.workflow.domain.core.validation.WorkflowPreconditions;
import io.workflow.domain.definition.model.DescriptorCompensation;
import io.workflow.domain.definition.model.StepContext;
import io.workflow.domain.definition.model.StepRef;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

public final class StepSpec<I, Q, R, C> {

    private final String id;
    private final Class<I> workflowInputType;
    private final WorkflowStepDescriptor<Q, R, C> descriptor;
    private final List<BuilderEntry<I>> targetEntries;
    private final Set<String> pendingSteps;
    private Predicate<? super StepContext<I>> condition;
    private StepRef<?> subsumedByParent;
    private Duration timeout;
    private RetryPolicy retryPolicy;
    private Duration compensationTimeout;
    private RetryPolicy compensationRetryPolicy;
    private boolean finalized;

    StepSpec(
            String id,
            Class<I> workflowInputType,
            WorkflowStepDescriptor<Q, R, C> descriptor,
            List<BuilderEntry<I>> targetEntries,
            Set<String> pendingSteps
    ) {
        this.id = WorkflowPreconditions.requireNonBlank(id, "id");
        this.workflowInputType = Objects.requireNonNull(workflowInputType, "workflowInputType");
        this.descriptor = Objects.requireNonNull(descriptor, "descriptor");
        this.targetEntries = targetEntries;
        this.pendingSteps = pendingSteps;
        this.timeout = descriptor.timeout();
        this.retryPolicy = descriptor.retryPolicy();
        if (descriptor.compensation() instanceof DescriptorCompensation.Compensable<Q, R, C> compensable) {
            this.compensationTimeout = compensable.timeout();
            this.compensationRetryPolicy = compensable.retryPolicy();
        }
        this.pendingSteps.add(this.id);
    }

    public StepSpec<I, Q, R, C> when(Predicate<? super StepContext<I>> condition) {
        this.condition = Objects.requireNonNull(condition, "condition");
        return this;
    }

    public StepSpec<I, Q, R, C> undoneBy(StepRef<?> parent) {
        this.subsumedByParent = Objects.requireNonNull(parent, "parent");
        return this;
    }

    public StepSpec<I, Q, R, C> timeout(Duration customTimeout) {
        this.timeout = WorkflowPreconditions.requirePositive(customTimeout, "customTimeout");
        return this;
    }

    public StepSpec<I, Q, R, C> retry(RetryPolicy customRetryPolicy) {
        this.retryPolicy = Objects.requireNonNull(customRetryPolicy, "customRetryPolicy");
        return this;
    }

    public StepSpec<I, Q, R, C> compensationTimeout(Duration customTimeout) {
        this.compensationTimeout = WorkflowPreconditions.requirePositive(customTimeout, "customTimeout");
        return this;
    }

    public StepSpec<I, Q, R, C> compensationRetry(RetryPolicy customRetryPolicy) {
        this.compensationRetryPolicy = Objects.requireNonNull(customRetryPolicy, "customRetryPolicy");
        return this;
    }

    public StepRef<R> input(Function<? super StepContext<I>, ? extends Q> requestMapper) {
        Objects.requireNonNull(requestMapper, "requestMapper");
        if (finalized) {
            throw new WorkflowDefinitionException("Step '" + id + "' has already been finalized");
        }
        finalized = true;
        pendingSteps.remove(id);
        BuilderEntry.StepEntry<I, Q, R, C> entry = new BuilderEntry.StepEntry<>(
                id,
                workflowInputType,
                descriptor,
                condition,
                subsumedByParent,
                timeout,
                retryPolicy,
                compensationTimeout,
                compensationRetryPolicy,
                requestMapper
        );
        targetEntries.add(entry);
        Class<R> resultType = descriptor.operation().resultType();
        return new StepRef<>(id, resultType);
    }
}
