package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response;

import java.util.List;

public record UpdateProductVariantResponse(
        String workflowId,
        String status,
        String currentStep,
        String productId,
        String variantId,
        String sku,
        boolean variantUpdated,
        CreateSellableProductResponse.PricePairResponse pricePair,
        List<String> inventoryItemIds,
        int compensatedPriceSetCount,
        boolean partiallyApplied,
        String errorMessage
) {}
