package com.grab.service.contract.http.merchandising.catalog;

import java.util.List;

public record VariationMatrixHttpRequest(
        List<Variant> variants,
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
            List<Variation> variations
    ) {}

    public record Variation(
            String optionId,
            String typeId
    ) {}
}
