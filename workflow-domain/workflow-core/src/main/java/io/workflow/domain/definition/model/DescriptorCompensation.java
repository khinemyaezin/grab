package io.workflow.domain.definition.model;

import io.workflow.domain.core.retry.RetryPolicy;
import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.time.Duration;
import java.util.Objects;
import java.util.function.BiFunction;

public sealed interface DescriptorCompensation<Q, R, C> permits
        DescriptorCompensation.ReadOnly,
        DescriptorCompensation.Irreversible,
        DescriptorCompensation.Subsumed,
        DescriptorCompensation.Compensable {

    TaskCompensationMode mode();

    record ReadOnly<Q, R>() implements DescriptorCompensation<Q, R, Void> {

        @Override
        public TaskCompensationMode mode() {
            return TaskCompensationMode.READ_ONLY;
        }
    }

    record Irreversible<Q, R>() implements DescriptorCompensation<Q, R, Void> {

        @Override
        public TaskCompensationMode mode() {
            return TaskCompensationMode.IRREVERSIBLE;
        }
    }

    record Subsumed<Q, R>() implements DescriptorCompensation<Q, R, Void> {

        @Override
        public TaskCompensationMode mode() {
            return TaskCompensationMode.SUBSUMED_BY_PARENT;
        }
    }

    record Compensable<Q, R, C>(
            String operation,
            Class<C> inputType,
            BiFunction<? super Q, ? super R, ? extends C> inputMapper,
            Duration timeout,
            RetryPolicy retryPolicy
    ) implements DescriptorCompensation<Q, R, C> {

        public Compensable {
            operation = WorkflowPreconditions.requireNonBlank(operation, "operation");
            inputType = Objects.requireNonNull(inputType, "inputType");
            inputMapper = Objects.requireNonNull(inputMapper, "inputMapper");
            timeout = WorkflowPreconditions.requirePositive(timeout, "timeout");
            retryPolicy = Objects.requireNonNull(retryPolicy, "retryPolicy");
        }

        @Override
        public TaskCompensationMode mode() {
            return TaskCompensationMode.COMPENSATED;
        }

        public Compensable<Q, R, C> withTimeout(Duration customTimeout) {
            return new Compensable<>(operation, inputType, inputMapper, customTimeout, retryPolicy);
        }

        public Compensable<Q, R, C> withRetryPolicy(RetryPolicy customRetryPolicy) {
            return new Compensable<>(operation, inputType, inputMapper, timeout, customRetryPolicy);
        }
    }
}
