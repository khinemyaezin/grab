package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow;

import com.catalog.application.model.write.RestoreProductSnapshotCommand;
import com.catalog.application.model.write.UpdateProductCommand;
import com.catalog.application.model.write.UpdateProductResult;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.update.RestoreProductSnapshotUndo;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateProductStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateProductStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductStepDescriptors;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.RestoreProductSnapshotWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.UpdateProductWorkflowMapper;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.CompensableStepHandler;
import io.workflow.domain.participant.handler.StepCall;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class UpdateProductStepHandler
        implements CompensableStepHandler<UpdateProductStepRequest, UpdateProductStepResult, RestoreProductSnapshotUndo> {

    private static final Logger log = Loggers.getLogger(UpdateProductStepHandler.class);
    private static final String MODULE = "catalog";

    private final CommandBus commandBus;
    private final UpdateProductWorkflowMapper updateMapper;
    private final RestoreProductSnapshotWorkflowMapper restoreMapper;

    public UpdateProductStepHandler(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            UpdateProductWorkflowMapper updateMapper,
            RestoreProductSnapshotWorkflowMapper restoreMapper
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus");
        this.updateMapper = Objects.requireNonNull(updateMapper, "updateMapper");
        this.restoreMapper = Objects.requireNonNull(restoreMapper, "restoreMapper");
    }

    @Override
    public WorkflowStepDescriptor<UpdateProductStepRequest, UpdateProductStepResult, RestoreProductSnapshotUndo> descriptor() {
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
        UpdateProductCommand command = updateMapper.toCommand(request);
        UpdateProductResult updated = commandBus.dispatch(command);
        return updateMapper.toResponse(updated);
    }

    @Override
    public void compensate(RestoreProductSnapshotUndo undoPayload, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = undoPayload.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        String productId = undoPayload.productId();
        log.info("Compensating catalog update-product executionId={} productId={}", executionId, productId);
        RestoreProductSnapshotCommand command = restoreMapper.toCommand(undoPayload);
        commandBus.dispatch(command);
    }
}
