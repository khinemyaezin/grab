package com.grab.service.contract.http.merchandising.inventory;

public record DeallocateStockHttpRequest(
        String sku,
        int quantity,
        String orderId,
        String createdBy,
        String scopeKey,
        String scopeId
) {}
