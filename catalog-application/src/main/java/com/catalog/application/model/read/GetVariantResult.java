package com.catalog.application.model.read;

import java.util.List;

public record GetVariantResult(
        String productId,
        String productName,
        long productVersion,
        String variantId,
        String sku,
        String barcode,
        String status,
        String matrixKey,
        List<Variation> variations,
        boolean manageInventory,
        long version,
        List<String> mediaIds,
        String thumbnailMediaId,
        List<String> salesChannelIds
) {
    public GetVariantResult {
        salesChannelIds = salesChannelIds == null ? List.of() : List.copyOf(salesChannelIds);
    }

    public record Variation(
            String optionId,
            String optionName,
            String typeId,
            String typeName
    ) {
    }
}
