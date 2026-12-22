package com.grab.service.contract.http.merchandising.catalog;

import java.util.List;

public record CatalogVariantHttpResponse(
        String id,
        String variantId,
        String productId,
        String productName,
        long productVersion,
        String sku,
        String barcode,
        String status,
        String matrixKey,
        boolean manageInventory,
        long version,
        List<Variation> variations,
        List<String> mediaIds,
        String thumbnailMediaId,
        List<Publication> publications
) {
    public record Variation(
            String optionId,
            String optionName,
            String typeId,
            String typeName
    ) {}

    public record Publication(
            String salesChannelId
    ) {}
}
