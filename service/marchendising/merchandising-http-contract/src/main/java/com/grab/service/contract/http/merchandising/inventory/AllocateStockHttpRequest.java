package com.grab.service.contract.http.merchandising.inventory;

import java.time.LocalDateTime;

public record AllocateStockHttpRequest(
        String sku,
        int quantity,
        String orderId,
        String orderLineId,
        String locationId,
        LocalDateTime expiresAt,
        String createdBy,
        String scopeKey,
        String scopeId
) {}
