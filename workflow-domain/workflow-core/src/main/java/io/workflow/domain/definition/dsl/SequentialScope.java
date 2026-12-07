package io.workflow.domain.definition.dsl;

import io.workflow.domain.definition.model.StepContext;
import io.workflow.domain.definition.model.StepRef;

import java.util.function.Predicate;

public interface SequentialScope<I> extends WorkflowScope<I> {

    SequentialScope<I> when(Predicate<? super StepContext<I>> condition);

    ParallelScope<I> parallel(String id);

    SequentialScope<I> hook(String hookName);

    <O> StepRef<O> run(String prefix, WorkflowFragment<I, O> fragment);
}
