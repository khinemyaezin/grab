package com.grab.service.contract.http.merchandising.pricing;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PriceListHttpResponse(
        String id,
        String title,
        String description,
        String status,
        String type,
        Instant startsAt,
        Instant endsAt,
        List<PriceListRuleHttpResponse> rules,
        List<PriceEntryHttpResponse> prices
) {
    public record PriceListRuleHttpResponse(
            String id,
            String attribute,
            List<String> values
    ) {}

    public record PriceEntryHttpResponse(
            String id,
            String title,
            String currencyCode,
            BigDecimal amount,
            Integer minQuantity,
            Integer maxQuantity,
            String priceSetId,
            String priceListId
    ) {}
}
