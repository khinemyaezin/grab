package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow;

import com.catalog.application.model.write.PublishProductTargetsCommand;
import com.catalog.application.model.write.PublishProductTargetsResult;
import com.catalog.application.model.write.UnpublishProductTargetsCommand;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishTargetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsUndo;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.PublishTargetsWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.UnpublishTargetsWorkflowMapper;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.CompensableStepHandler;
import io.workflow.domain.participant.handler.StepCall;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class PublishTargetsStepHandler
        implements CompensableStepHandler<PublishTargetsStepRequest, PublishTargetsStepResult, UnpublishTargetsUndo> {

    private static final Logger log = Loggers.getLogger(PublishTargetsStepHandler.class);
    private static final String MODULE = "catalog";

    private final CommandBus commandBus;
    private final PublishTargetsWorkflowMapper publishMapper;
    private final UnpublishTargetsWorkflowMapper unpublishMapper;

    public PublishTargetsStepHandler(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            PublishTargetsWorkflowMapper publishMapper,
            UnpublishTargetsWorkflowMapper unpublishMapper
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus");
        this.publishMapper = Objects.requireNonNull(publishMapper, "publishMapper");
        this.unpublishMapper = Objects.requireNonNull(unpublishMapper, "unpublishMapper");
    }

    @Override
    public WorkflowStepDescriptor<PublishTargetsStepRequest, PublishTargetsStepResult, UnpublishTargetsUndo> descriptor() {
        return SharedSellableProductStepDescriptors.PUBLISH_TARGETS;
    }

    @Override
    public PublishTargetsStepResult invoke(PublishTargetsStepRequest request, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = request.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        String productId = request.productId();
        log.info("Dispatching catalog publish-targets workflow step executionId={} productId={}", executionId, productId);
        PublishProductTargetsCommand command = publishMapper.toCommand(request);
        PublishProductTargetsResult result = commandBus.dispatch(command);
        return publishMapper.toResponse(result);
    }

    @Override
    public void compensate(UnpublishTargetsUndo undoPayload, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = undoPayload.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        String productId = undoPayload.productId();
        log.info("Compensating catalog publish-targets executionId={} productId={}", executionId, productId);
        UnpublishProductTargetsCommand command = unpublishMapper.toCommand(undoPayload);
        commandBus.dispatch(command);
    }
}
