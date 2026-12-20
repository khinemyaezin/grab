package com.grab.service.contract.http.merchandising.pricing;

import java.util.List;

public record ListVariantPriceSetLinksHttpRequest(
        List<String> variantIds
) {}
