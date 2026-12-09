package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response;

import java.util.List;

public record UpdateSellableProductResponse(
        String workflowId,
        String status,
        String currentStep,
        String productId,
        List<CreateSellableProductResponse.PricePairResponse> pricePairs,
        List<String> inventoryItemIds,
        String errorMessage
) {}
