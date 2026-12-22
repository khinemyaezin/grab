package com.grab.service.contract.http.checkout.cart;

import java.math.BigDecimal;
import java.util.List;

public record CartHttpResponse(
        String cartId,
        String guestToken,
        String salesChannelId,
        String channelType,
        String regionId,
        String currencyCode,
        String status,
        List<CartLineHttpResponse> lines,
        boolean priceAdjusted
) {
    public record CartLineHttpResponse(
            String lineId,
            String variantId,
            String productId,
            String sellerId,
            String title,
            String sku,
            String barcode,
            String itemCondition,
            String conditionNote,
            BigDecimal unitPrice,
            int quantity
    ) {
    }
}
