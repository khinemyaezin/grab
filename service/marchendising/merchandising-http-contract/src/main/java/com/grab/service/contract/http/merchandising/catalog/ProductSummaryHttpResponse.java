package com.grab.service.contract.http.merchandising.catalog;

import java.util.List;

public record ProductSummaryHttpResponse(
        String productId,
        String productName,
        String status,
        String slug,
        String categoryName,
        String categoryId,
        String condition,
        String conditionNote,
        Media thumbnail,
        List<Publication> publications
) {
    public record Media(
            String id,
            String storageKey,
            String url,
            String contentType,
            int rank
    ) {}

    public record Publication(
            String salesChannelId
    ) {}
}
