package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow;

import com.catalog.application.model.write.UnpublishProductTargetsCommand;
import com.catalog.application.model.write.UnpublishProductTargetsResult;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductStepDescriptors;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.UnpublishTargetsForwardWorkflowMapper;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.StepCall;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class UnpublishTargetsForwardStepHandler
        implements WorkflowStepHandler<UnpublishTargetsStepRequest, UnpublishTargetsStepResult> {

    private static final Logger log = Loggers.getLogger(UnpublishTargetsForwardStepHandler.class);
    private static final String MODULE = "catalog";

    private final CommandBus commandBus;
    private final UnpublishTargetsForwardWorkflowMapper mapper;

    public UnpublishTargetsForwardStepHandler(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            UnpublishTargetsForwardWorkflowMapper mapper
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public WorkflowStepDescriptor<UnpublishTargetsStepRequest, UnpublishTargetsStepResult, ?> descriptor() {
        return UpdateSellableProductStepDescriptors.UNPUBLISH_TARGETS_FORWARD;
    }

    @Override
    public UnpublishTargetsStepResult invoke(UnpublishTargetsStepRequest request, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = request.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        String productId = request.productId();
        log.info("Dispatching catalog unpublish-targets-forward workflow step executionId={} productId={}", executionId, productId);
        UnpublishProductTargetsCommand command = mapper.toCommand(request);
        UnpublishProductTargetsResult result = commandBus.dispatch(command);
        return mapper.toResponse(result);
    }
}
