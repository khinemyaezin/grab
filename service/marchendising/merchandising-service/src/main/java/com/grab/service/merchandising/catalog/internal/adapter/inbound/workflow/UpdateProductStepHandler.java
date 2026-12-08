package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow;

import com.catalog.application.model.write.UpdateProductCommand;
import com.catalog.application.model.write.UpdateProductResult;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateProductStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateProductStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductStepDescriptors;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.UpdateProductWorkflowMapper;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.StepCall;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class UpdateProductStepHandler
        implements WorkflowStepHandler<UpdateProductStepRequest, UpdateProductStepResult> {

    private static final Logger log = Loggers.getLogger(UpdateProductStepHandler.class);
    private static final String MODULE = "catalog";

    private final CommandBus commandBus;
    private final UpdateProductWorkflowMapper mapper;

    public UpdateProductStepHandler(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            UpdateProductWorkflowMapper mapper
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public WorkflowStepDescriptor<UpdateProductStepRequest, UpdateProductStepResult, ?> descriptor() {
        return UpdateSellableProductStepDescriptors.UPDATE_PRODUCT;
    }

    @Override
    public UpdateProductStepResult invoke(UpdateProductStepRequest request, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = request.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        String productId = request.productId();
        log.info("Dispatching catalog update-product workflow step executionId={} productId={}", executionId, productId);
        UpdateProductCommand command = mapper.toCommand(request);
        UpdateProductResult updated = commandBus.dispatch(command);
        return mapper.toResponse(updated);
    }
}
