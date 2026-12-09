package com.grab.service.workflow.internal.definition.sellableproduct.create;

import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductInput;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductStepDescriptors;
import com.grab.service.workflow.internal.adapter.outbound.notification.WorkflowTerminalDetails;
import com.grab.service.workflow.internal.adapter.outbound.notification.WorkflowTerminalNotificationMapper;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import org.springframework.stereotype.Component;

@Component
public final class CreateSellableProductNotificationMapper
        implements WorkflowTerminalNotificationMapper<CreateSellableProductInput> {

    @Override
    public String workflowName() {
        return CreateSellableProductStepDescriptors.WORKFLOW_NAME;
    }

    @Override
    public Class<CreateSellableProductInput> inputType() {
        return CreateSellableProductInput.class;
    }

    @Override
    public WorkflowTerminalDetails map(WorkflowExecutionState state, CreateSellableProductInput input) {
        String recipientId = input.actorId();
        boolean partiallyApplied = WorkflowTerminalNotificationMapper.hasUncompensatedSucceededNodes(state);
        return new WorkflowTerminalDetails(recipientId, partiallyApplied);
    }
}
