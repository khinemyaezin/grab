package com.grab.service.contract.http.channel.discovery;

import java.util.Map;

public record VariantOfferHttpResponse(
        String variantId,
        String sku,
        String barcode,
        String title,
        String status,
        Map<String, String> optionValues,
        int availableQty,
        boolean inStock,
        boolean buyable,
        String amount,
        String originalAmount
) {
}
