package com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepResult;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper.UpsertVariantPricesWorkflowMapper;
import com.pricing.application.model.write.UpdateVariantPriceCommand;
import com.pricing.application.model.write.UpdateVariantPriceResult;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.StepCall;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Component
public final class UpsertVariantPricesStepHandler
        implements WorkflowStepHandler<UpsertVariantPricesStepRequest, UpsertVariantPricesStepResult> {

    private static final Logger log = Loggers.getLogger(UpsertVariantPricesStepHandler.class);
    private static final String MODULE = "pricing";

    private final CommandBus commandBus;
    private final UpsertVariantPricesWorkflowMapper mapper;

    public UpsertVariantPricesStepHandler(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            UpsertVariantPricesWorkflowMapper mapper
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public WorkflowStepDescriptor<UpsertVariantPricesStepRequest, UpsertVariantPricesStepResult, ?> descriptor() {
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
        List<UpsertVariantPricesStepRequest.PriceAssignmentLine> lines = request.lines();
        List<PricePair> pairs = new ArrayList<>();
        if (lines != null) {
            for (UpsertVariantPricesStepRequest.PriceAssignmentLine line : lines) {
                UpdateVariantPriceCommand command = mapper.toCommand(merchantId, productId, line);
                UpdateVariantPriceResult result = commandBus.dispatch(command);
                String variantId = line.variantId();
                String sku = line.sku();
                String priceSetId = result.priceSetId();
                pairs.add(new PricePair(variantId, sku, priceSetId));
            }
        }
        return new UpsertVariantPricesStepResult(List.copyOf(pairs));
    }
}
