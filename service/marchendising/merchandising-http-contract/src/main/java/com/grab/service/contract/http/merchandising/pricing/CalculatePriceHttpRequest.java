package com.grab.service.contract.http.merchandising.pricing;

import java.util.List;
import java.util.Map;

public record CalculatePriceHttpRequest(
        List<String> priceSetIds,
        String currencyCode,
        Integer quantity,
        Map<String, String> attributes
) {}
