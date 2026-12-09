package com.catalog.application.model.write;

public record UpdateVariantResult(
        String productId,
        String variantId,
        String sku,
        String status,
        String previousSku,
        boolean previousManageInventory
) {

    public UpdateVariantResult(String productId, String variantId, String sku, String status) {
        this(productId, variantId, sku, status, sku, false);
    }
}
