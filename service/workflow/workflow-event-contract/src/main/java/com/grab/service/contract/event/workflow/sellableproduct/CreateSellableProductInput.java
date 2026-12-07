package com.grab.service.contract.event.workflow.sellableproduct;

import java.math.BigDecimal;
import java.util.List;

public record CreateSellableProductInput(
        String merchantId,
        String actorId,
        ProductInput product,
        List<VariantTypeInput> variantTypes,
        List<PricingLineInput> pricingLines,
        List<InventoryLineInput> inventoryLines,
        List<PublicationLineInput> publicationLines,
        List<MediaInput> medias,
        List<DescriptionInput> descriptions
) {

    public record ProductInput(
            String name,
            String categoryId,
            String condition,
            String slug,
            String status,
            List<VariantInput> variants
    ) {}

    public record VariantInput(
            String sku,
            List<VariationInput> variations,
            Boolean manageInventory
    ) {}

    public record VariationInput(
            String typeId,
            String optionId
    ) {}

    public record VariantTypeInput(
            String typeId,
            List<VariantOptionInput> options
    ) {}

    public record VariantOptionInput(
            String optionId
    ) {}

    public record PricingLineInput(
            String sku,
            String title,
            String currencyCode,
            BigDecimal amount,
            Integer minQuantity,
            Integer maxQuantity,
            List<PriceRuleInput> rules
    ) {}

    public record PriceRuleInput(
            String attribute,
            String value,
            String operator,
            Integer priority
    ) {}

    public record InventoryLineInput(
            String sku,
            String locationId,
            int initialQuantity,
            Integer safetyStock,
            Integer reorderPoint,
            Integer reorderQuantity,
            Integer maxStock
    ) {}

    public record PublicationLineInput(
            String sku,
            String salesChannelId
    ) {}

    public record MediaInput(
            String id,
            String storageKey,
            String contentType,
            Integer rank
    ) {}

    public record DescriptionInput(
            String id,
            String name,
            String title,
            String description
    ) {}
}
