package com.grab.service.sellerbff.internal.command.model;

import com.grab.framework.cqrs.command.Command;
import com.grab.service.contract.event.workflow.sellableproduct.CreateSellableProductInput;

import java.util.List;

public final class SellerWorkflowCommands {

    private SellerWorkflowCommands() {
    }

    public record StartCreateSellableProductWorkflowCommand(
            String merchantId,
            String actorId,
            String idempotencyKey,
            CreateSellableProductInput input
    ) implements Command<CreateSellableProductWorkflowResult> {}

    public record CreateSellableProductWorkflowResult(
            String workflowId,
            String status,
            String currentStep,
            String productId,
            List<PricePairResult> pricePairs,
            List<String> inventoryItemIds,
            String errorMessage
    ) {}

    public record PricePairResult(
            String variantId,
            String sku,
            String priceSetId
    ) {}
}
