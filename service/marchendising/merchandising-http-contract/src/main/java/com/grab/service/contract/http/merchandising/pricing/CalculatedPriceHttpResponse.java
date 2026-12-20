package com.grab.service.contract.http.merchandising.pricing;

import java.math.BigDecimal;

public record CalculatedPriceHttpResponse(
        String id,
        String currencyCode,
        BigDecimal calculatedAmount,
        boolean calculatedPricePriceList,
        boolean calculatedPriceTaxInclusive,
        BigDecimal originalAmount,
        boolean originalPricePriceList,
        boolean originalPriceTaxInclusive
) {}
