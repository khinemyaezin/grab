package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow;

import com.catalog.application.model.write.ApplyProductStatusCommand;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.create.ApplyStatusStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductStepDescriptors;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.ApplyProductStatusWorkflowMapper;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.StepCall;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class UpdateProductStatusStepHandler implements WorkflowStepHandler<ApplyStatusStepRequest, WorkflowUnit> {

    private static final Logger log = Loggers.getLogger(UpdateProductStatusStepHandler.class);
    private static final String MODULE = "catalog";

    private final CommandBus commandBus;
    private final ApplyProductStatusWorkflowMapper mapper;

    public UpdateProductStatusStepHandler(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            ApplyProductStatusWorkflowMapper mapper
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public WorkflowStepDescriptor<ApplyStatusStepRequest, WorkflowUnit, ?> descriptor() {
        return UpdateSellableProductStepDescriptors.UPDATE_STATUS;
    }

    @Override
    public WorkflowUnit invoke(ApplyStatusStepRequest request, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = request.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        String productId = request.productId();
        log.info("Dispatching catalog update-status workflow step executionId={} productId={}", executionId, productId);
        ApplyProductStatusCommand command = mapper.toCommand(request);
        commandBus.dispatch(command);
        return WorkflowUnit.INSTANCE;
    }
}
