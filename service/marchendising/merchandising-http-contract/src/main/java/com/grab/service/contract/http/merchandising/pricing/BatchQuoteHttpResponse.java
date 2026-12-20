package com.grab.service.contract.http.merchandising.pricing;

import java.util.Map;

public record BatchQuoteHttpResponse(
        Map<String, PriceQuoteHttpResponse> quotes
) {}
