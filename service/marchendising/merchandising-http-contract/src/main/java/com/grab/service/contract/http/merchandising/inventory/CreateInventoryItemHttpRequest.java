package com.grab.service.contract.http.merchandising.inventory;

public record CreateInventoryItemHttpRequest(
        String sku,
        String variantId,
        String merchantId,
        String locationId,
        int initialQuantity,
        Integer safetyStock,
        Integer reorderPoint,
        Integer reorderQuantity,
        Integer maxStock,
        String createdBy,
        String scopeKey,
        String scopeId
) {}
