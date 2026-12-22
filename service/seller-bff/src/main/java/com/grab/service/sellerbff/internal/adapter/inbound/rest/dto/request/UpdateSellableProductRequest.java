package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record UpdateSellableProductRequest(
        @NotBlank String productId,
        Long expectedProductVersion,
        @NotNull @Valid ProductPayload product,
        @Valid List<PricingLinePayload> pricingLines,
        @Valid List<InventoryLinePayload> inventoryLines,
        @Valid List<CreateSellableProductRequest.PublicationLinePayload> publicationLines,
        @Valid List<CreateSellableProductRequest.PublicationLinePayload> unpublishLines,
        @Valid List<CreateSellableProductRequest.MediaPayload> medias,
        @Valid List<CreateSellableProductRequest.DescriptionPayload> descriptions,
        String idempotencyKey
) {

    public record ProductPayload(
            @NotBlank String name,
            @NotBlank String categoryId,
            @NotBlank String condition,
            @Size(max = 500) String conditionNote,
            String slug,
            String status,
            @Valid VariantSyncPayload variantSync
    ) {}

    public record VariantSyncPayload(
            String intent,
            @Valid List<VariantOverridePayload> overrides,
            @Valid List<VariantTypePayload> variantTypes
    ) {}

    public record VariantOverridePayload(
            @NotBlank String sku,
            @Size(max = 32) String barcode,
            String matrixKey,
            @Valid List<CreateSellableProductRequest.VariationPayload> variations,
            Boolean manageInventory
    ) {}

    public record VariantTypePayload(
            @NotBlank String typeId,
            @Valid List<VariantOptionPayload> options
    ) {}

    public record VariantOptionPayload(
            @NotBlank String optionId,
            String optionName
    ) {}

    public record PricingLinePayload(
            @NotBlank String sku,
            String variantId,
            String title,
            @NotBlank String currencyCode,
            @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal amount,
            @Min(1) Integer minQuantity,
            @Min(1) Integer maxQuantity,
            @Valid List<CreateSellableProductRequest.PriceRulePayload> rules
    ) {}

    public record InventoryLinePayload(
            @NotBlank String sku,
            String locationId,
            String inventoryItemId,
            @NotBlank String op,
            @Valid CreateInventoryPayload create,
            @Valid AdjustInventoryPayload adjust
    ) {}

    public record CreateInventoryPayload(
            @Min(0) int initialQuantity,
            @Min(0) Integer safetyStock,
            @Min(0) Integer reorderPoint,
            @Min(0) Integer reorderQuantity,
            @Min(0) Integer maxStock
    ) {}

    public record AdjustInventoryPayload(
            @Min(0) int newOnHandQuantity,
            String reason
    ) {}
}
