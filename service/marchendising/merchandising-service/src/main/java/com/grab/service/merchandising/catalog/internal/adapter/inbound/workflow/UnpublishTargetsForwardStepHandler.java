package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow;

import com.catalog.application.model.write.PublishProductTargetsCommand;
import com.catalog.application.model.write.UnpublishProductTargetsCommand;
import com.catalog.application.model.write.UnpublishProductTargetsResult;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.shared.RepublishTargetsUndo;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductStepDescriptors;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.RepublishTargetsWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.UnpublishTargetsForwardWorkflowMapper;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.CompensableStepHandler;
import io.workflow.domain.participant.handler.StepCall;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class UnpublishTargetsForwardStepHandler
        implements CompensableStepHandler<UnpublishTargetsStepRequest, UnpublishTargetsStepResult, RepublishTargetsUndo> {

    private static final Logger log = Loggers.getLogger(UnpublishTargetsForwardStepHandler.class);
    private static final String MODULE = "catalog";

    private final CommandBus commandBus;
    private final UnpublishTargetsForwardWorkflowMapper unpublishMapper;
    private final RepublishTargetsWorkflowMapper republishMapper;

    public UnpublishTargetsForwardStepHandler(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            UnpublishTargetsForwardWorkflowMapper unpublishMapper,
            RepublishTargetsWorkflowMapper republishMapper
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus");
        this.unpublishMapper = Objects.requireNonNull(unpublishMapper, "unpublishMapper");
        this.republishMapper = Objects.requireNonNull(republishMapper, "republishMapper");
    }

    @Override
    public WorkflowStepDescriptor<UnpublishTargetsStepRequest, UnpublishTargetsStepResult, RepublishTargetsUndo> descriptor() {
        return UpdateSellableProductStepDescriptors.UNPUBLISH_TARGETS;
    }

    @Override
    public UnpublishTargetsStepResult invoke(UnpublishTargetsStepRequest request, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = request.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        String productId = request.productId();
        log.info("Dispatching catalog unpublish-targets-forward workflow step executionId={} productId={}", executionId, productId);
        UnpublishProductTargetsCommand command = unpublishMapper.toCommand(request);
        UnpublishProductTargetsResult result = commandBus.dispatch(command);
        return unpublishMapper.toResponse(result);
    }

    @Override
    public void compensate(RepublishTargetsUndo undoPayload, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = undoPayload.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        String productId = undoPayload.productId();
        log.info("Compensating catalog unpublish-targets executionId={} productId={}", executionId, productId);
        PublishProductTargetsCommand command = republishMapper.toCommand(undoPayload);
        commandBus.dispatch(command);
    }
}
