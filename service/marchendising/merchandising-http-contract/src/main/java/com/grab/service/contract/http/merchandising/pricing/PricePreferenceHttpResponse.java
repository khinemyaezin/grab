package com.grab.service.contract.http.merchandising.pricing;

public record PricePreferenceHttpResponse(
        String id,
        String attribute,
        String value,
        boolean taxInclusive
) {}
