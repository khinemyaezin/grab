package com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateVariantPriceSetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateVariantPriceSetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.create.DeletePriceSetsUndo;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper.CreateVariantPriceSetsWorkflowMapper;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper.DeletePriceSetsWorkflowMapper;
import com.pricing.application.model.write.CreateVariantPriceSetsBatchCommand;
import com.pricing.application.model.write.CreateVariantPriceSetsBatchResult;
import com.pricing.application.model.write.DeletePriceSetsBatchCommand;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.CompensableStepHandler;
import io.workflow.domain.participant.handler.StepCall;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class CreateVariantPriceSetsStepHandler
        implements CompensableStepHandler<CreateVariantPriceSetsStepRequest, CreateVariantPriceSetsStepResult, DeletePriceSetsUndo> {

    private static final Logger log = Loggers.getLogger(CreateVariantPriceSetsStepHandler.class);
    private static final String MODULE = "pricing";

    private final CommandBus commandBus;
    private final CreateVariantPriceSetsWorkflowMapper createMapper;
    private final DeletePriceSetsWorkflowMapper deleteMapper;

    public CreateVariantPriceSetsStepHandler(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            CreateVariantPriceSetsWorkflowMapper createMapper,
            DeletePriceSetsWorkflowMapper deleteMapper
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus");
        this.createMapper = Objects.requireNonNull(createMapper, "createMapper");
        this.deleteMapper = Objects.requireNonNull(deleteMapper, "deleteMapper");
    }

    @Override
    public WorkflowStepDescriptor<CreateVariantPriceSetsStepRequest, CreateVariantPriceSetsStepResult, DeletePriceSetsUndo> descriptor() {
        return CreateSellableProductStepDescriptors.CREATE_VARIANT_PRICE_SETS;
    }

    @Override
    public CreateVariantPriceSetsStepResult invoke(CreateVariantPriceSetsStepRequest request, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = request.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        String productId = request.productId();
        log.info("Dispatching pricing create-variant-price-sets workflow step executionId={} productId={}", executionId, productId);
        CreateVariantPriceSetsBatchCommand command = createMapper.toCommand(request);
        CreateVariantPriceSetsBatchResult result = commandBus.dispatch(command);
        return createMapper.toResponse(result);
    }

    @Override
    public void compensate(DeletePriceSetsUndo undoPayload, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = undoPayload.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        log.info("Compensating pricing create-variant-price-sets executionId={}", executionId);
        DeletePriceSetsBatchCommand command = deleteMapper.toCommand(undoPayload);
        commandBus.dispatch(command);
    }
}
