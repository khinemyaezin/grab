package com.grab.service.contract.http.merchandising.catalog;

public record CatalogCategoryHttpResponse(
        String id,
        String name,
        String parentId,
        boolean active,
        boolean listingAllowed,
        String listingRestriction
) {}
