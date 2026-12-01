package com.grab.service.contract.http.merchandising.inventory;

public record ReorderSuggestionHttpResponse(
        String inventoryItemId,
        String sku,
        String productName,
        String productVariantId,
        String locationId,
        int currentAvailable,
        int reorderPoint,
        int suggestedQuantity,
        String priority
) {}
