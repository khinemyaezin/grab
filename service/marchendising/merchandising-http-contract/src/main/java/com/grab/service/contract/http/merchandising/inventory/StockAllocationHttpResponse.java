package com.grab.service.contract.http.merchandising.inventory;

import java.time.LocalDateTime;

public record StockAllocationHttpResponse(
        String reservationId,
        String orderId,
        String sku,
        String locationId,
        int quantity,
        String status,
        LocalDateTime expiresAt
) {}
