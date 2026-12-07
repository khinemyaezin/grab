package io.workflow.domain.definition.dsl;

import io.workflow.domain.definition.model.StepRef;

@FunctionalInterface
public interface WorkflowFragment<I, O> {

    StepRef<O> compose(SequentialScope<I> scope);
}
