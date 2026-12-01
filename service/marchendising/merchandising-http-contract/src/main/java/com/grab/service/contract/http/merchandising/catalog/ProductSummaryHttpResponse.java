package com.grab.service.contract.http.merchandising.catalog;

public record ProductSummaryHttpResponse(
        String productId,
        String productName,
        String status,
        String slug,
        String categoryName,
        String categoryId
) {}
