package com.grab.service.contract.http.merchandising.catalog;

public record CatalogVariantSliceHttpResponse(
        String variantId,
        String productId,
        String merchantId,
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
}
