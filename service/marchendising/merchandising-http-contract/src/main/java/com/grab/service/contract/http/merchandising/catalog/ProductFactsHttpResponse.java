package com.grab.service.contract.http.merchandising.catalog;

import java.util.List;
import java.util.Map;

public record ProductFactsHttpResponse(
        String productId,
        String merchantId,
        String categoryId,
        String title,
        String slug,
        String description,
        String thumbnail,
        String condition,
        String conditionNote,
        String status,
        List<ProductOptionHttpResponse> options,
        List<VariantFactsHttpResponse> variants
) {
    public record ProductOptionHttpResponse(String name, List<String> values) {}

    public record VariantFactsHttpResponse(
            String productId,
            String variantId,
            String sku,
            String barcode,
            String title,
            String status,
            boolean manageInventory,
            Map<String, String> optionValues,
            List<String> salesChannelIds
    ) {
    }
}
