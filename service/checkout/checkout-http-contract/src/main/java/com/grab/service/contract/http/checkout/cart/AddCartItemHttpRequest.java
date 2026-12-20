package com.grab.service.contract.http.checkout.cart;

import java.math.BigDecimal;

public record AddCartItemHttpRequest(
        String guestToken,
        String salesChannelId,
        String regionId,
        String currencyCode,
        String variantId,
        int quantity,
        BigDecimal displayedAmount
) {}
