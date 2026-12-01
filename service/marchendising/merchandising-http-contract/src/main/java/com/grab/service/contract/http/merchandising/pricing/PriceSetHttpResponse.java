package com.grab.service.contract.http.merchandising.pricing;

import java.util.List;

public record PriceSetHttpResponse(
        String id,
        List<PriceListHttpResponse.PriceEntryHttpResponse> prices
) {}
