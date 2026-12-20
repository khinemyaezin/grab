package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response;

import java.util.List;

public record VariationMatrixResponse(
        List<Variant> variants,
        List<String> collapsedSku,
        List<VariantType> variantTypes
) {
    public record VariantType(
            String typeId,
            List<VariantOption> options
    ) {}

    public record VariantOption(
            String optionId
    ) {}

    public record Variant(
            String matrixKey,
            String originalMatrixKey,
            List<Variation> variations
    ) {}

    public record Variation(
            String optionId,
            String typeId
    ) {}
}
