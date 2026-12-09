package com.grab.service.workflow.internal.definition.sellableproduct.updatevariant;

import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantInput;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantStepDescriptors;
import com.grab.service.workflow.internal.adapter.outbound.notification.WorkflowTerminalDetails;
import com.grab.service.workflow.internal.adapter.outbound.notification.WorkflowTerminalNotificationMapper;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import org.springframework.stereotype.Component;

@Component
public final class UpdateProductVariantNotificationMapper
        implements WorkflowTerminalNotificationMapper<UpdateProductVariantInput> {

    @Override
    public String workflowName() {
        return UpdateProductVariantStepDescriptors.WORKFLOW_NAME;
    }

    @Override
    public Class<UpdateProductVariantInput> inputType() {
        return UpdateProductVariantInput.class;
    }

    @Override
    public WorkflowTerminalDetails map(WorkflowExecutionState state, UpdateProductVariantInput input) {
        String recipientId = input.actorId();
        boolean partiallyApplied = WorkflowTerminalNotificationMapper.hasUncompensatedSucceededNodes(state);
        return new WorkflowTerminalDetails(recipientId, partiallyApplied);
    }
}
