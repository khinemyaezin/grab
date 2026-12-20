package com.grab.service.contract.event.workflow.sellableproduct.updatevariant;

import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;

import java.util.List;

public record UpdateProductVariantResult(
        String productId,
        String variantId,
        String sku,
        boolean variantUpdated,
        PricePair pricePair,
        List<String> inventoryItemIds,
        int compensatedPriceSetCount,
        boolean partiallyApplied
) {}
