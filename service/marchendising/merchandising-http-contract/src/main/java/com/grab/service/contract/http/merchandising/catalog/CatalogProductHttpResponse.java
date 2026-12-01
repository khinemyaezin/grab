package com.grab.service.contract.http.merchandising.catalog;

import java.util.List;

public record CatalogProductHttpResponse(
        String id,
        String name,
        String categoryId,
        String categoryName,
        String condition,
        String status,
        String slug,
        List<CatalogVariantHttpResponse> variants
) {}
