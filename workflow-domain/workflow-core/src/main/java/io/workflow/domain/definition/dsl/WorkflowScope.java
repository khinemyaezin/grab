package io.workflow.domain.definition.dsl;

import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.definition.model.StepContext;
import io.workflow.domain.definition.model.StepRef;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;

import java.time.Duration;
import java.util.function.Function;
import java.util.function.Predicate;

public interface WorkflowScope<I> {

    <Q, R, C> StepSpec<I, Q, R, C> step(String id, WorkflowStepDescriptor<Q, R, C> descriptor);

    SequentialScope<I> group(String id);

    <O> StepRef<O> map(String id, Class<O> outputType, Function<? super StepContext<I>, ? extends O> mapper);

    <P> StepRef<P> waitFor(String id, String signalType, Class<P> payloadType, Duration timeout);

    <P> StepRef<P> waitFor(
            String id,
            String signalType,
            Class<P> payloadType,
            Duration timeout,
            Predicate<? super StepContext<I>> condition
    );

    StepRef<WorkflowUnit> delay(String id, Duration delay);

    StepRef<WorkflowUnit> delay(String id, Duration delay, Predicate<? super StepContext<I>> condition);
}
