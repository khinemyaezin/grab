package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response;

public record VariantPriceSetLinkResponse(
        String variantId,
        String priceSetId,
        String productId,
        String sku,
        String merchantId
) {}
