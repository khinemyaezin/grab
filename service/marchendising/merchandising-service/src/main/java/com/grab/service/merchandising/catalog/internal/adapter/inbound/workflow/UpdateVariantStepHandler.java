package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow;

import com.catalog.application.model.write.RestoreVariantCommand;
import com.catalog.application.model.write.UpdateVariantCommand;
import com.catalog.application.model.write.UpdateVariantResult;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.RestoreVariantUndo;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateVariantStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateVariantStepResult;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.RestoreVariantWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.UpdateVariantWorkflowMapper;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.CompensableStepHandler;
import io.workflow.domain.participant.handler.StepCall;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class UpdateVariantStepHandler
        implements CompensableStepHandler<UpdateVariantStepRequest, UpdateVariantStepResult, RestoreVariantUndo> {

    private static final Logger log = Loggers.getLogger(UpdateVariantStepHandler.class);
    private static final String MODULE = "catalog";

    private final CommandBus commandBus;
    private final UpdateVariantWorkflowMapper updateMapper;
    private final RestoreVariantWorkflowMapper restoreMapper;

    public UpdateVariantStepHandler(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            UpdateVariantWorkflowMapper updateMapper,
            RestoreVariantWorkflowMapper restoreMapper
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus");
        this.updateMapper = Objects.requireNonNull(updateMapper, "updateMapper");
        this.restoreMapper = Objects.requireNonNull(restoreMapper, "restoreMapper");
    }

    @Override
    public WorkflowStepDescriptor<UpdateVariantStepRequest, UpdateVariantStepResult, RestoreVariantUndo> descriptor() {
        return UpdateProductVariantStepDescriptors.UPDATE_VARIANT;
    }

    @Override
    public UpdateVariantStepResult invoke(UpdateVariantStepRequest request, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = request.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        String productId = request.productId();
        String variantId = request.variantId();
        log.info(
                "Dispatching catalog update-variant workflow step executionId={} productId={} variantId={}",
                executionId,
                productId,
                variantId
        );
        UpdateVariantCommand command = updateMapper.toCommand(request);
        UpdateVariantResult updated = commandBus.dispatch(command);
        return updateMapper.toResponse(updated);
    }

    @Override
    public void compensate(RestoreVariantUndo undoPayload, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = undoPayload.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        String variantId = undoPayload.variantId();
        log.info("Compensating catalog update-variant executionId={} variantId={}", executionId, variantId);
        RestoreVariantCommand command = restoreMapper.toCommand(undoPayload);
        commandBus.dispatch(command);
    }
}
