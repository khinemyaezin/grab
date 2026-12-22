package com.catalog.application.model.read;

public record FindCatalogVariantSliceResult(
        String variantId,
        String productId,
        String sellerId,
        String sku,
        String barcode,
        String title,
        String slug,
        String productStatus,
        String itemCondition,
        String conditionNote,
        boolean untracked,
        String media
) {
    public boolean active() {
        return "ACTIVE".equals(productStatus);
    }
}
