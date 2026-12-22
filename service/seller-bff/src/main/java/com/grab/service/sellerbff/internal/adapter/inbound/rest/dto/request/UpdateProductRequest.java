package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request;

import jakarta.validation.constraints.Size;

import java.util.List;

public record UpdateProductRequest(
        String name,
        String categoryId,
        String condition,
        @Size(max = 500) String conditionNote,
        String slug,
        Long expectedProductVersion,
        VariantSync variantSync
) {
    public enum VariantSyncIntent {
        LEAVE_AS_IS,
        FULL_SYNC,
        COLLAPSE_TO_STANDALONE
    }

    public record VariantSync(
            VariantSyncIntent intent,
            List<Variant> overrides,
            List<VariantType> variantTypes
    ) {
    }

    public record Variant(
            String sku,
            @Size(max = 32) String barcode,
            String matrixKey,
            List<Variation> variations,
            Boolean manageInventory
    ) {
    }

    public record Variation(
            String typeId,
            String optionId
    ) {
    }

    public record VariantType(
            String typeId,
            List<VariantOption> options
    ) {
    }

    public record VariantOption(
            String optionId,
            String optionName
    ) {
    }
}
