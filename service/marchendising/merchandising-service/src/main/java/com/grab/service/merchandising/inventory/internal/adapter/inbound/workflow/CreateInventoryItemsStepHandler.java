package com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.create.DiscontinueInventoryUndo;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper.CreateInventoryItemsWorkflowMapper;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper.DiscontinueInventoryItemsWorkflowMapper;
import com.inventory.application.model.write.CreateInventoryItemsBatchCommand;
import com.inventory.application.model.write.CreateInventoryItemsBatchResult;
import com.inventory.application.model.write.DiscontinueInventoryItemsBatchCommand;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.CompensableStepHandler;
import io.workflow.domain.participant.handler.StepCall;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class CreateInventoryItemsStepHandler
        implements CompensableStepHandler<CreateInventoryItemsStepRequest, CreateInventoryItemsStepResult, DiscontinueInventoryUndo> {

    private static final Logger log = Loggers.getLogger(CreateInventoryItemsStepHandler.class);
    private static final String MODULE = "inventory";

    private final CommandBus commandBus;
    private final CreateInventoryItemsWorkflowMapper createMapper;
    private final DiscontinueInventoryItemsWorkflowMapper discontinueMapper;

    public CreateInventoryItemsStepHandler(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            CreateInventoryItemsWorkflowMapper createMapper,
            DiscontinueInventoryItemsWorkflowMapper discontinueMapper
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus");
        this.createMapper = Objects.requireNonNull(createMapper, "createMapper");
        this.discontinueMapper = Objects.requireNonNull(discontinueMapper, "discontinueMapper");
    }

    @Override
    public WorkflowStepDescriptor<CreateInventoryItemsStepRequest, CreateInventoryItemsStepResult, DiscontinueInventoryUndo> descriptor() {
        return CreateSellableProductStepDescriptors.CREATE_INVENTORY_ITEMS;
    }

    @Override
    public CreateInventoryItemsStepResult invoke(CreateInventoryItemsStepRequest request, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = request.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        log.info("Dispatching inventory create-items workflow step executionId={}", executionId);
        CreateInventoryItemsBatchCommand command = createMapper.toCommand(request);
        CreateInventoryItemsBatchResult result = commandBus.dispatch(command);
        return createMapper.toResponse(result);
    }

    @Override
    public void compensate(DiscontinueInventoryUndo undoPayload, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = undoPayload.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        log.info("Compensating inventory create-items executionId={}", executionId);
        DiscontinueInventoryItemsBatchCommand command = discontinueMapper.toCommand(undoPayload);
        commandBus.dispatch(command);
    }
}
