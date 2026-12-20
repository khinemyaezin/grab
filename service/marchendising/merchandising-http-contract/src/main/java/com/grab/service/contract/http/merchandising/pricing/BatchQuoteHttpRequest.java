package com.grab.service.contract.http.merchandising.pricing;

import java.util.List;

public record BatchQuoteHttpRequest(
        List<String> variantIds,
        String currencyCode,
        int quantity,
        String salesChannelId,
        String regionId
) {}
