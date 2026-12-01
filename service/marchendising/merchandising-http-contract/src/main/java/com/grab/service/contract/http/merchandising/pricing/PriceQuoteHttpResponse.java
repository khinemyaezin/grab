package com.grab.service.contract.http.merchandising.pricing;

import java.math.BigDecimal;

public record PriceQuoteHttpResponse(
        BigDecimal amount,
        BigDecimal originalAmount,
        String currencyCode,
        String priceSetId
) {}
