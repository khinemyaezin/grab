package com.catalog.application.model.read;

import java.util.List;

public record GetProductResult(
        String id,
        String name,
        Category category,
        String condition,
        String conditionNote,
        String status,
        String slug,
        long version,
        List<Description> descriptions,
        List<Media> medias,
        List<Variant> variants,
        List<VariantType> variantTypes
) {
    public record Publication(String salesChannelId) {
    }

    public record Description(
            String id,
            String name,
            String title,
            String description
    ) {
    }

    public record Media(
            String id,
            String storageKey,
            String url,
            String contentType,
            int rank
    ) {
    }

    public record Category(
            String id,
            String name
    ) {
    }

    public record Variant(
            String id,
            String sku,
            String barcode,
            String status,
            String matrixKey,
            List<Variation> variations,
            boolean manageInventory,
            long version,
            List<String> mediaIds,
            String thumbnailMediaId,
            List<Publication> publications
    ) {
        public Variant {
            publications = publications == null ? List.of() : List.copyOf(publications);
        }
    }

    public record Variation(
            String optionId,
            String optionName,
            String typeId,
            String typeName
    ) {
    }

    public record VariantType(
            String typeId,
            String typeName,
            List<VariantOption> options
    ) {
    }

    public record VariantOption(
            String optionId,
            String optionName
    ) {
    }
}
