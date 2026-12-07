package com.grab.service.contract.event.workflow.sellableproduct;

import java.util.List;

public record CreateSellableProductResult(
        String productId,
        List<ResolvedVariant> variants,
        List<PricePair> pricePairs,
        List<String> inventoryItemIds,
        List<PublishedTarget> publishedTargets
) {

    public record ResolvedVariant(
            String variantId,
            String sku
    ) {}

    public record PricePair(
            String variantId,
            String sku,
            String priceSetId
    ) {}

    public record PublishedTarget(
            String variantId,
            String salesChannelId
    ) {}
}
