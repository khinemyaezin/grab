package com.pricing.application.model.write;

import java.util.List;

public record CreateVariantPriceSetsBatchResult(
        List<AssignedPair> pairs
) {

    public record AssignedPair(
            String variantId,
            String sku,
            String priceSetId
    ) {}
}
