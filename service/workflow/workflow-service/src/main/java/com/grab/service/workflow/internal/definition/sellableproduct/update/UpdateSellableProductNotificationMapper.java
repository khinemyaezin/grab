package com.grab.service.workflow.internal.definition.sellableproduct.update;

import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductInput;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductStepDescriptors;
import com.grab.service.workflow.internal.adapter.outbound.notification.WorkflowTerminalDetails;
import com.grab.service.workflow.internal.adapter.outbound.notification.WorkflowTerminalNotificationMapper;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import org.springframework.stereotype.Component;

@Component
public final class UpdateSellableProductNotificationMapper
        implements WorkflowTerminalNotificationMapper<UpdateSellableProductInput> {

    @Override
    public String workflowName() {
        return UpdateSellableProductStepDescriptors.WORKFLOW_NAME;
    }

    @Override
    public Class<UpdateSellableProductInput> inputType() {
        return UpdateSellableProductInput.class;
    }

    @Override
    public WorkflowTerminalDetails map(WorkflowExecutionState state, UpdateSellableProductInput input) {
        String recipientId = input.actorId();
        boolean partiallyApplied = WorkflowTerminalNotificationMapper.hasUncompensatedSucceededNodes(state);
        return new WorkflowTerminalDetails(recipientId, partiallyApplied);
    }
}
