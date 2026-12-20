package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response;

import java.util.List;

public record CreateSellableProductResponse(
        String workflowId,
        String status,
        String currentStep,
        String productId,
        List<PricePairResponse> pricePairs,
        List<String> inventoryItemIds,
        String errorMessage
) {

    public record PricePairResponse(
            String variantId,
            String sku,
            String priceSetId
    ) {}
}
