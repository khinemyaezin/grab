package com.grab.service.contract.event.workflow.sellableproduct.update;

import com.grab.service.contract.event.workflow.sellableproduct.shared.DescriptionInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.InventorySyncLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.MediaInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PriceRuleInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublicationLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.VariationInput;

import java.math.BigDecimal;
import java.util.List;

public record UpdateSellableProductInput(
        String merchantId,
        String actorId,
        String productId,
        Long expectedProductVersion,
        ProductInput product,
        List<PricingLineInput> pricingLines,
        List<InventorySyncLineInput> inventoryLines,
        List<PublicationLineInput> publicationLines,
        List<PublicationLineInput> unpublishLines,
        List<MediaInput> medias,
        List<DescriptionInput> descriptions
) {
    public record ProductInput(
            String name,
            String categoryId,
            String condition,
            String conditionNote,
            String slug,
            String status,
            VariantSyncInput variantSync
    ) {
    }

    public record VariantSyncInput(
            String intent,
            List<VariantOverrideInput> overrides,
            List<VariantTypeInput> variantTypes
    ) {}

    public record VariantOverrideInput(
            String sku,
            String barcode,
            String matrixKey,
            List<VariationInput> variations,
            Boolean manageInventory
    ) {
    }

    public record VariantTypeInput(
            String typeId,
            List<VariantOptionInput> options
    ) {}

    public record VariantOptionInput(
            String optionId,
            String optionName
    ) {}

    public record PricingLineInput(
            String sku,
            String variantId,
            String title,
            String currencyCode,
            BigDecimal amount,
            Integer minQuantity,
            Integer maxQuantity,
            List<PriceRuleInput> rules
    ) {}
}
