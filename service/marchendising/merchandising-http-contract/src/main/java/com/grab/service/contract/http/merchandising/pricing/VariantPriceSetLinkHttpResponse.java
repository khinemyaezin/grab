package com.grab.service.contract.http.merchandising.pricing;

public record VariantPriceSetLinkHttpResponse(
        String variantId,
        String priceSetId,
        String productId,
        String sku,
        String merchantId
) {}
