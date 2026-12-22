package com.grab.service.contract.event.workflow.sellableproduct.create;

import com.grab.service.contract.event.workflow.sellableproduct.shared.DescriptionInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.MediaInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PriceRuleInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublicationLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.VariationInput;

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
            String conditionNote,
            String slug,
            String status,
            List<VariantInput> variants
    ) {
    }

    public record VariantInput(
            String sku,
            String barcode,
            List<VariationInput> variations,
            Boolean manageInventory
    ) {
    }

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

    public record InventoryLineInput(
            String sku,
            String locationId,
            int initialQuantity,
            Integer safetyStock,
            Integer reorderPoint,
            Integer reorderQuantity,
            Integer maxStock
    ) {}
}
