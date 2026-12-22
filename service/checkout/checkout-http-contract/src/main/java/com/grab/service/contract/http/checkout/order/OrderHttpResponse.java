package com.grab.service.contract.http.checkout.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderHttpResponse(
        String id,
        String orderNumber,
        String customerId,
        String salesChannelId,
        String regionId,
        String currencyCode,
        BigDecimal subtotal,
        BigDecimal taxTotal,
        BigDecimal totalAmount,
        String status,
        List<OrderLineItemHttpResponse> items,
        Instant createdAt
) {
    public record OrderLineItemHttpResponse(
            String id,
            String variantId,
            String sku,
            String barcode,
            String title,
            String itemCondition,
            String conditionNote,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal
    ) {
    }
}
