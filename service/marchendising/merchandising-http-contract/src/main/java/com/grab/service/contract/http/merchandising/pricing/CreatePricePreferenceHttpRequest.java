package com.grab.service.contract.http.merchandising.pricing;

public record CreatePricePreferenceHttpRequest(
        String attribute,
        String value,
        boolean taxInclusive
) {}
