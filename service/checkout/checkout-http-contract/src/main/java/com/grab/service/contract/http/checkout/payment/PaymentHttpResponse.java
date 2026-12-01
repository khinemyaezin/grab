package com.grab.service.contract.http.checkout.payment;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentHttpResponse(
        String id,
        String orderId,
        BigDecimal amount,
        String currencyCode,
        String status,
        String transactionReference,
        Instant createdAt
) {}
