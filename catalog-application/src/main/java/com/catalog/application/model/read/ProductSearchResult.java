package com.catalog.application.model.read;

import java.util.List;

public record ProductSearchResult(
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
    public record Publication(String salesChannelId) {
    }

    public record Media(
            String id,
            String storageKey,
            String url,
            String contentType,
            int rank
    ) {
    }
}
