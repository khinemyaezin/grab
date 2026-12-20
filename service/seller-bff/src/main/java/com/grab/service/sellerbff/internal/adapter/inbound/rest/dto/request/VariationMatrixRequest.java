package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record VariationMatrixRequest(
        @Valid List<Variant> variants,
        @Valid List<VariantType> variantTypes
) {
    public record VariantType(
            @NotBlank String typeId,
            @Valid List<VariantOption> options
    ) {}

    public record VariantOption(
            @NotBlank String optionId
    ) {}

    public record Variant(
            String matrixKey,
            @Valid List<Variation> variations
    ) {}

    public record Variation(
            @NotBlank String optionId,
            @NotBlank String typeId
    ) {}
}
