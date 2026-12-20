package com.grab.service.contract.http.merchandising.catalog;

public record CatalogVariantSliceHttpResponse(
        String variantId,
        String productId,
        String merchantId,
        String sku,
        String title,
        String slug,
        String productStatus,
        boolean untracked,
        String media
) {}
