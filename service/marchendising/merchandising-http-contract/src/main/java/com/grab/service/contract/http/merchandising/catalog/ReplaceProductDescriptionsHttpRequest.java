package com.grab.service.contract.http.merchandising.catalog;

import java.util.List;

public record ReplaceProductDescriptionsHttpRequest(
        String merchantId,
        String productId,
        List<Description> descriptions
) {
    public record Description(
            String id,
            String name,
            String title,
            String description
    ) {}
}
