package io.workflow.domain.participant.handler;

import io.workflow.domain.definition.model.WorkflowStepDescriptor;

public interface CompensableStepHandler<Q, R, C> extends WorkflowStepHandler<Q, R> {

    @Override
    WorkflowStepDescriptor<Q, R, C> descriptor();

    void compensate(C undoPayload, StepCall call);
}
