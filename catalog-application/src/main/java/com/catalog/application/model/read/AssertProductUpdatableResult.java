package com.catalog.application.model.read;

import java.util.List;

public record AssertProductUpdatableResult(
        String productId,
        String currentStatus,
        List<VariantTrackingInfo> variants
) {

    public record VariantTrackingInfo(
            String variantId,
            String sku,
            boolean manageInventory
    ) {}
}
