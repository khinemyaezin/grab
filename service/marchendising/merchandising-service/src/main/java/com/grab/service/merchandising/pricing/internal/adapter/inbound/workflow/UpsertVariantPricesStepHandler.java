package com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.shared.RevertVariantPricesUndo;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepResult;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper.RevertVariantPricesWorkflowMapper;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper.UpsertVariantPricesWorkflowMapper;
import com.pricing.application.model.write.RevertVariantPricesBatchCommand;
import com.pricing.application.model.write.UpsertVariantPricesBatchCommand;
import com.pricing.application.model.write.UpsertVariantPricesBatchResult;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.CompensableStepHandler;
import io.workflow.domain.participant.handler.StepCall;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class UpsertVariantPricesStepHandler
        implements CompensableStepHandler<UpsertVariantPricesStepRequest, UpsertVariantPricesStepResult, RevertVariantPricesUndo> {

    private static final Logger log = Loggers.getLogger(UpsertVariantPricesStepHandler.class);
    private static final String MODULE = "pricing";

    private final CommandBus commandBus;
    private final UpsertVariantPricesWorkflowMapper upsertMapper;
    private final RevertVariantPricesWorkflowMapper revertMapper;

    public UpsertVariantPricesStepHandler(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            UpsertVariantPricesWorkflowMapper upsertMapper,
            RevertVariantPricesWorkflowMapper revertMapper
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus");
        this.upsertMapper = Objects.requireNonNull(upsertMapper, "upsertMapper");
        this.revertMapper = Objects.requireNonNull(revertMapper, "revertMapper");
    }

    @Override
    public WorkflowStepDescriptor<UpsertVariantPricesStepRequest, UpsertVariantPricesStepResult, RevertVariantPricesUndo> descriptor() {
        return SharedSellableProductStepDescriptors.UPSERT_VARIANT_PRICES;
    }

    @Override
    public UpsertVariantPricesStepResult invoke(UpsertVariantPricesStepRequest request, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = request.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        String productId = request.productId();
        log.info(
                "Dispatching pricing upsert-variant-prices workflow step executionId={} productId={}",
                executionId,
                productId
        );
        UpsertVariantPricesBatchCommand command = upsertMapper.toCommand(request);
        UpsertVariantPricesBatchResult result = commandBus.dispatch(command);
        return upsertMapper.toResponse(result);
    }

    @Override
    public void compensate(RevertVariantPricesUndo undoPayload, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = undoPayload.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        log.info("Compensating pricing upsert-variant-prices executionId={}", executionId);
        RevertVariantPricesBatchCommand command = revertMapper.toCommand(undoPayload);
        commandBus.dispatch(command);
    }
}
