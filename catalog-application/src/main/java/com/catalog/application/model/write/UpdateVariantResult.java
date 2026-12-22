package com.catalog.application.model.write;

public record UpdateVariantResult(
        String productId,
        String variantId,
        String sku,
        String barcode,
        String status,
        String previousSku,
        String previousBarcode,
        boolean previousManageInventory
) {
}
