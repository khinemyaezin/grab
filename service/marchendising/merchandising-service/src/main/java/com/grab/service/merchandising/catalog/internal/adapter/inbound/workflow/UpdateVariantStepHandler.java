package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow;

import com.catalog.application.model.write.UpdateVariantCommand;
import com.catalog.application.model.write.UpdateVariantResult;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateVariantStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateVariantStepResult;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.UpdateVariantWorkflowMapper;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.StepCall;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class UpdateVariantStepHandler
        implements WorkflowStepHandler<UpdateVariantStepRequest, UpdateVariantStepResult> {

    private static final Logger log = Loggers.getLogger(UpdateVariantStepHandler.class);
    private static final String MODULE = "catalog";

    private final CommandBus commandBus;
    private final UpdateVariantWorkflowMapper mapper;

    public UpdateVariantStepHandler(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            UpdateVariantWorkflowMapper mapper
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public WorkflowStepDescriptor<UpdateVariantStepRequest, UpdateVariantStepResult, ?> descriptor() {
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
        UpdateVariantCommand command = mapper.toCommand(request);
        UpdateVariantResult updated = commandBus.dispatch(command);
        return mapper.toResponse(updated);
    }
}
