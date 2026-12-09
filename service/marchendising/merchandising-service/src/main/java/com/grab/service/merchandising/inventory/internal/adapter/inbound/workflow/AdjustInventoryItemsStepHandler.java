package com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AdjustInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AdjustInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper.AdjustInventoryItemsWorkflowMapper;
import com.inventory.application.model.write.AdjustInventoryItemsBatchCommand;
import com.inventory.application.model.write.AdjustInventoryItemsBatchResult;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.StepCall;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class AdjustInventoryItemsStepHandler
        implements WorkflowStepHandler<AdjustInventoryItemsStepRequest, AdjustInventoryItemsStepResult> {

    private static final Logger log = Loggers.getLogger(AdjustInventoryItemsStepHandler.class);
    private static final String MODULE = "inventory";

    private final CommandBus commandBus;
    private final AdjustInventoryItemsWorkflowMapper mapper;

    public AdjustInventoryItemsStepHandler(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            AdjustInventoryItemsWorkflowMapper mapper
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public WorkflowStepDescriptor<AdjustInventoryItemsStepRequest, AdjustInventoryItemsStepResult, ?> descriptor() {
        return SharedSellableProductStepDescriptors.ADJUST_INVENTORY_ITEMS;
    }

    @Override
    public AdjustInventoryItemsStepResult invoke(AdjustInventoryItemsStepRequest request, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = request.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        log.info("Dispatching inventory adjust-items workflow step executionId={}", executionId);
        AdjustInventoryItemsBatchCommand command = mapper.toCommand(request);
        AdjustInventoryItemsBatchResult result = commandBus.dispatch(command);
        return mapper.toResponse(result);
    }
}
