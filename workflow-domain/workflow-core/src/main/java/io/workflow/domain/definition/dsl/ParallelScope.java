package io.workflow.domain.definition.dsl;

import io.workflow.domain.definition.model.StepContext;

import java.util.function.Predicate;

public interface ParallelScope<I> extends WorkflowScope<I> {

    ParallelScope<I> when(Predicate<? super StepContext<I>> condition);
}
