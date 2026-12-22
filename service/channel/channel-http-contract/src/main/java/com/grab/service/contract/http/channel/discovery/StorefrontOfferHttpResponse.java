package com.grab.service.contract.http.channel.discovery;

import java.util.List;

public record StorefrontOfferHttpResponse(
        String productId,
        String merchantId,
        String sellerType,
        String categoryId,
        String title,
        String slug,
        String description,
        String thumbnail,
        String condition,
        String conditionNote,
        String productStatus,
        boolean published,
        boolean hasStock,
        boolean buyable,
        String minPrice,
        String maxPrice,
        List<VariantOfferHttpResponse> variants
) {
}
