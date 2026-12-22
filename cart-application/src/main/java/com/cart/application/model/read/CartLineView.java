package com.cart.application.model.read;

import java.math.BigDecimal;

public record CartLineView(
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
