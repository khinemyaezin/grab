package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record CreateSellableProductRequest(
        @NotNull @Valid ProductPayload product,
        @Valid List<VariantTypePayload> variantTypes,
        @Valid List<PricingLinePayload> pricingLines,
        @Valid List<InventoryLinePayload> inventoryLines,
        @Valid List<PublicationLinePayload> publicationLines,
        @Valid List<MediaPayload> medias,
        @Valid List<DescriptionPayload> descriptions,
        String idempotencyKey
) {

    public record ProductPayload(
            @NotBlank String name,
            @NotBlank String categoryId,
            @NotBlank String condition,
            @Size(max = 500) String conditionNote,
            String slug,
            String status,
            @NotEmpty @Valid List<VariantPayload> variants
    ) {}

    public record VariantPayload(
            String sku,
            @Size(max = 32) String barcode,
            @Valid List<VariationPayload> variations,
            Boolean manageInventory
    ) {}

    public record VariationPayload(
            @NotBlank String typeId,
            @NotBlank String optionId
    ) {}

    public record VariantTypePayload(
            @NotBlank String typeId,
            @Valid List<VariantOptionPayload> options
    ) {}

    public record VariantOptionPayload(
            @NotBlank String optionId
    ) {}

    public record PricingLinePayload(
            String sku,
            String title,
            @NotBlank String currencyCode,
            @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal amount,
            @Min(1) Integer minQuantity,
            @Min(1) Integer maxQuantity,
            @Valid List<PriceRulePayload> rules
    ) {}

    public record PriceRulePayload(
            @NotBlank String attribute,
            @NotBlank String value,
            String operator,
            Integer priority
    ) {}

    public record InventoryLinePayload(
            String sku,
            @NotBlank String locationId,
            @Min(0) int initialQuantity,
            @Min(0) Integer safetyStock,
            @Min(0) Integer reorderPoint,
            @Min(0) Integer reorderQuantity,
            @Min(0) Integer maxStock
    ) {}

    public record PublicationLinePayload(
            String sku,
            @NotBlank String salesChannelId
    ) {}

    public record MediaPayload(
            String id,
            @NotBlank String storageKey,
            String contentType,
            Integer rank
    ) {}

    public record DescriptionPayload(
            String id,
            @NotBlank String name,
            String title,
            @NotBlank String description
    ) {}
}
