package com.grab.service.contract.event.workflow.sellableproduct.update;

import java.util.List;

public record ProductBeforeSnapshotPayload(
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

    public record DescriptionSnapshot(
            String id,
            String name,
            String title,
            String description
    ) {}

    public record MediaSnapshot(
            String id,
            String storageKey,
            String url,
            String contentType,
            int rank
    ) {}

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
    }

    public record VariationSnapshot(
            String typeId,
            String optionId
    ) {}
}
