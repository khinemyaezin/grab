package com.grab.service.contract.http.merchandising.inventory;

import java.time.LocalDateTime;

public record StockMovementHttpResponse(
        String id,
        String inventoryItemId,
        String type,
        int quantity,
        int quantityBefore,
        int quantityAfter,
        int onHandBefore,
        int onHandAfter,
        int reservedBefore,
        int reservedAfter,
        String referenceId,
        LocalDateTime createdAt
) {}
