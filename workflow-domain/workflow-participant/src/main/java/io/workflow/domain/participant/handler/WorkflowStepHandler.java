package io.workflow.domain.participant.handler;

import io.workflow.domain.definition.model.WorkflowStepDescriptor;

public interface WorkflowStepHandler<Q, R> {

    WorkflowStepDescriptor<Q, R, ?> descriptor();

    R invoke(Q request, StepCall call);
}
