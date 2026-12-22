package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record UpdateProductVariantRequest(
        @NotBlank String productId,
        @NotBlank String variantId,
        Long expectedProductVersion,
        Long expectedVariantVersion,
        @NotBlank String sku,
        @Size(max = 32) String barcode,
        Boolean manageInventory,
        @Valid PricePayload price,
        @Valid List<UpdateSellableProductRequest.InventoryLinePayload> inventoryLines,
        List<String> publishSalesChannelIds,
        List<String> unpublishSalesChannelIds,
        String idempotencyKey
) {

    public record PricePayload(
            String title,
            @NotBlank String currencyCode,
            @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal amount,
            @Min(1) Integer minQuantity,
            @Min(1) Integer maxQuantity,
            @Valid List<CreateSellableProductRequest.PriceRulePayload> rules
    ) {
    }
}
