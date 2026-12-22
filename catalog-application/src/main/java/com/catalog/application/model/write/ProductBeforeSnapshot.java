package com.catalog.application.model.write;

import java.util.List;

public record ProductBeforeSnapshot(
        String name,
        String categoryId,
        String condition,
        String conditionNote,
        String status,
        String slug,
        List<DescriptionSnapshot> descriptions,
        List<MediaSnapshot> medias,
        List<VariantSnapshot> variants
) {

    public ProductBeforeSnapshot {
        descriptions = descriptions == null ? List.of() : List.copyOf(descriptions);
        medias = medias == null ? List.of() : List.copyOf(medias);
        variants = variants == null ? List.of() : List.copyOf(variants);
    }

    public record DescriptionSnapshot(
            String id,
            String name,
            String title,
            String description
    ) {
    }

    public record MediaSnapshot(
            String id,
            String storageKey,
            String url,
            String contentType,
            int rank
    ) {
    }

    public record VariantSnapshot(
            String variantId,
            String sku,
            String barcode,
            String status,
            boolean manageInventory,
            List<VariationSnapshot> variations,
            List<String> mediaIds,
            String thumbnailMediaId
    ) {
        public VariantSnapshot {
            variations = variations == null ? List.of() : List.copyOf(variations);
            mediaIds = mediaIds == null ? List.of() : List.copyOf(mediaIds);
        }
    }

    public record VariationSnapshot(
            String typeId,
            String optionId
    ) {
    }
}
