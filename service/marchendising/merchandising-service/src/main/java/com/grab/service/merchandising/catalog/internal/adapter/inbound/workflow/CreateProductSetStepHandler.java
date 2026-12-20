package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow;

import com.catalog.application.model.write.CreateProductSetCommand;
import com.catalog.application.model.write.CreateProductSetResult;
import com.catalog.application.model.write.DeleteProductCommand;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateProductSetStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateProductSetStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.create.DeleteProductUndo;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.CreateProductSetWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.DeleteProductWorkflowMapper;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.CompensableStepHandler;
import io.workflow.domain.participant.handler.StepCall;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class CreateProductSetStepHandler
        implements CompensableStepHandler<CreateProductSetStepRequest, CreateProductSetStepResult, DeleteProductUndo> {

    private static final Logger log = Loggers.getLogger(CreateProductSetStepHandler.class);
    private static final String MODULE = "catalog";

    private final CommandBus commandBus;
    private final CreateProductSetWorkflowMapper createMapper;
    private final DeleteProductWorkflowMapper deleteMapper;

    public CreateProductSetStepHandler(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            CreateProductSetWorkflowMapper createMapper,
            DeleteProductWorkflowMapper deleteMapper
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus");
        this.createMapper = Objects.requireNonNull(createMapper, "createMapper");
        this.deleteMapper = Objects.requireNonNull(deleteMapper, "deleteMapper");
    }

    @Override
    public WorkflowStepDescriptor<CreateProductSetStepRequest, CreateProductSetStepResult, DeleteProductUndo> descriptor() {
        return CreateSellableProductStepDescriptors.CREATE_PRODUCT_SET;
    }

    @Override
    public CreateProductSetStepResult invoke(CreateProductSetStepRequest request, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = request.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        log.info("Dispatching catalog create-product-set workflow step executionId={}", executionId);
        CreateProductSetCommand command = createMapper.toCommand(request);
        CreateProductSetResult created = commandBus.dispatch(command);
        return createMapper.toResponse(created);
    }

    @Override
    public void compensate(DeleteProductUndo undoPayload, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = undoPayload.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        String productId = undoPayload.productId();
        log.info("Compensating catalog create-product-set executionId={} productId={}", executionId, productId);
        DeleteProductCommand command = deleteMapper.toCommand(undoPayload);
        commandBus.dispatch(command);
    }
}
