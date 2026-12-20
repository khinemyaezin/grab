package io.workflow.domain.definition.model;

import io.workflow.domain.core.exception.WorkflowDefinitionException;
import io.workflow.domain.core.retry.RetryPolicy;
import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.time.Duration;
import java.util.Objects;
import java.util.function.BiFunction;

public record WorkflowStepDescriptor<Q, R, C>(
        WorkflowOperation<Q, R> operation,
        Duration timeout,
        RetryPolicy retryPolicy,
        DescriptorCompensation<Q, R, C> compensation
) {

    private static final Duration DEFAULT_TIMEOUT = Duration.ofMinutes(10);

    public WorkflowStepDescriptor {
        operation = Objects.requireNonNull(operation, "operation");
        timeout = WorkflowPreconditions.requirePositive(timeout, "timeout");
        retryPolicy = Objects.requireNonNull(retryPolicy, "retryPolicy");
        compensation = Objects.requireNonNull(compensation, "compensation");
        boolean readOnlyMismatch = operation.effect() == TaskEffect.READ_ONLY
                && compensation.mode() != TaskCompensationMode.READ_ONLY;
        if (readOnlyMismatch) {
            throw new WorkflowDefinitionException("Read-only operation must use READ_ONLY compensation mode");
        }
        boolean mutatingMismatch = operation.effect() == TaskEffect.MUTATING
                && compensation.mode() == TaskCompensationMode.READ_ONLY;
        if (mutatingMismatch) {
            throw new WorkflowDefinitionException("Mutating operation cannot use READ_ONLY compensation mode");
        }
    }

    /**
     * Requires forward op (Q -> R), undo op (C), and a BiFunction<Q, R, C>
     * that derives the undo payload from the original request and result.
     */
    public static <Q, R, C> WorkflowStepDescriptor<Q, R, C> compensable(
            String operationName,
            Class<Q> requestType,
            Class<R> resultType,
            String compensationOperation,
            Class<C> compensationInputType,
            BiFunction<? super Q, ? super R, ? extends C> compensationInputMapper
    ) {
        WorkflowOperation<Q, R> op = WorkflowOperation.mutation(operationName, requestType, resultType);
        DescriptorCompensation.Compensable<Q, R, C> comp = new DescriptorCompensation.Compensable<>(
                compensationOperation,
                compensationInputType,
                compensationInputMapper,
                DEFAULT_TIMEOUT,
                RetryPolicy.DEFAULT
        );
        return new WorkflowStepDescriptor<>(op, DEFAULT_TIMEOUT, RetryPolicy.DEFAULT, comp);
    }

    /**
     * Declares a mutating step whose side effect is automatically undone
     * when a parent COMPENSATED step rolls back (wired via .undoneBy(parentRef) in WorkflowBuilder).
     */
    public static <Q, R> WorkflowStepDescriptor<Q, R, Void> subsumed(
            String operationName,
            Class<Q> requestType,
            Class<R> resultType
    ) {
        WorkflowOperation<Q, R> op = WorkflowOperation.mutation(operationName, requestType, resultType);
        return new WorkflowStepDescriptor<>(op, DEFAULT_TIMEOUT, RetryPolicy.DEFAULT, new DescriptorCompensation.Subsumed<>());
    }

    /***
     * Declares a mutating step with no automated rollback (NEEDS_ATTENTION if a later step fails).
     */
        public static <Q, R> WorkflowStepDescriptor<Q, R, Void> irreversible(
            String operationName,
            Class<Q> requestType,
            Class<R> resultType
    ) {
        WorkflowOperation<Q, R> op = WorkflowOperation.mutation(operationName, requestType, resultType);
        return new WorkflowStepDescriptor<>(op, DEFAULT_TIMEOUT, RetryPolicy.DEFAULT, new DescriptorCompensation.Irreversible<>());
    }

    /**
     * Declares a read-only check/query ignored during compensation.
     */
    public static <Q, R> WorkflowStepDescriptor<Q, R, Void> assertion(
            String operationName,
            Class<Q> requestType,
            Class<R> resultType
    ) {
        WorkflowOperation<Q, R> op = WorkflowOperation.assertion(operationName, requestType, resultType);
        return new WorkflowStepDescriptor<>(op, DEFAULT_TIMEOUT, RetryPolicy.DEFAULT, new DescriptorCompensation.ReadOnly<>());
    }

    public TaskCompensationMode compensationMode() {
        return compensation.mode();
    }

    public WorkflowStepDescriptor<Q, R, C> withTimeout(Duration customTimeout) {
        return new WorkflowStepDescriptor<>(operation, customTimeout, retryPolicy, compensation);
    }

    public WorkflowStepDescriptor<Q, R, C> withRetryPolicy(RetryPolicy customRetryPolicy) {
        return new WorkflowStepDescriptor<>(operation, timeout, customRetryPolicy, compensation);
    }

    public WorkflowStepDescriptor<Q, R, C> withCompensationTimeout(Duration customTimeout) {
        if (!(compensation instanceof DescriptorCompensation.Compensable<Q, R, C> compensable)) {
            throw new WorkflowDefinitionException("Only COMPENSATED descriptor supports compensationTimeout");
        }
        DescriptorCompensation<Q, R, C> updated = compensable.withTimeout(customTimeout);
        return new WorkflowStepDescriptor<>(operation, timeout, retryPolicy, updated);
    }

    public WorkflowStepDescriptor<Q, R, C> withCompensationRetryPolicy(RetryPolicy customRetryPolicy) {
        if (!(compensation instanceof DescriptorCompensation.Compensable<Q, R, C> compensable)) {
            throw new WorkflowDefinitionException("Only COMPENSATED descriptor supports compensationRetryPolicy");
        }
        DescriptorCompensation<Q, R, C> updated = compensable.withRetryPolicy(customRetryPolicy);
        return new WorkflowStepDescriptor<>(operation, timeout, retryPolicy, updated);
    }
}
