package com.grab.service.sellerbff.internal.command.model;

import com.grab.framework.cqrs.command.Command;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductInput;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductInput;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantInput;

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

    public record StartUpdateSellableProductWorkflowCommand(
            String merchantId,
            String actorId,
            String idempotencyKey,
            UpdateSellableProductInput input
    ) implements Command<UpdateSellableProductWorkflowResult> {}

    public record StartUpdateProductVariantWorkflowCommand(
            String merchantId,
            String actorId,
            String idempotencyKey,
            UpdateProductVariantInput input
    ) implements Command<UpdateProductVariantWorkflowResult> {}

    public record CreateSellableProductWorkflowResult(
            String workflowId,
            String status,
            String currentStep,
            String productId,
            List<PricePairResult> pricePairs,
            List<String> inventoryItemIds,
            String errorMessage
    ) {}

    public record UpdateSellableProductWorkflowResult(
            String workflowId,
            String status,
            String currentStep,
            String productId,
            List<PricePairResult> pricePairs,
            List<String> inventoryItemIds,
            String errorMessage
    ) {}

    public record UpdateProductVariantWorkflowResult(
            String workflowId,
            String status,
            String currentStep,
            String productId,
            String variantId,
            String sku,
            boolean variantUpdated,
            PricePairResult pricePair,
            List<String> inventoryItemIds,
            int compensatedPriceSetCount,
            boolean partiallyApplied,
            String errorMessage
    ) {}

    public record PricePairResult(
            String variantId,
            String sku,
            String priceSetId
    ) {}
}
