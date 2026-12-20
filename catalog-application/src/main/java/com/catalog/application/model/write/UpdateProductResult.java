package com.catalog.application.model.write;

import java.util.List;

public record UpdateProductResult(
        String productId,
        String name,
        String categoryId,
        String condition,
        String status,
        String slug,
        List<GetProductPayload.Description> descriptions,
        List<GetProductPayload.Media> medias,
        List<VariantRef> variants,
        ProductBeforeSnapshot beforeSnapshot,
        List<String> pendingRemovedVariantIds
) {

    public UpdateProductResult(
            String productId,
            String name,
            String categoryId,
            String condition,
            String status,
            String slug,
            List<GetProductPayload.Description> descriptions,
            List<GetProductPayload.Media> medias,
            List<VariantRef> variants
    ) {
        this(productId, name, categoryId, condition, status, slug, descriptions, medias, variants, null, List.of());
    }

    public UpdateProductResult {
        descriptions = descriptions == null ? List.of() : List.copyOf(descriptions);
        medias = medias == null ? List.of() : List.copyOf(medias);
        variants = variants == null ? List.of() : List.copyOf(variants);
        pendingRemovedVariantIds = pendingRemovedVariantIds == null
                ? List.of()
                : List.copyOf(pendingRemovedVariantIds);
    }

    public record VariantRef(String variantId, String sku) {
    }
}
