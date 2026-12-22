package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response;

import java.util.List;

public record ProductSummaryResponse(
        String productId,
        String productName,
        String status,
        String slug,
        String categoryName,
        String categoryId,
        String condition,
        String conditionNote,
        ProductResponse.Media thumbnail,
        List<VariantResponse.Publication> publications
) {
}
