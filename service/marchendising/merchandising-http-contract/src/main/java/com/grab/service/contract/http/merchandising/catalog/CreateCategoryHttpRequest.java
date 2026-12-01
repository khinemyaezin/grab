package com.grab.service.contract.http.merchandising.catalog;

public record CreateCategoryHttpRequest(
        String name,
        String parentId,
        Boolean active,
        Boolean listingAllowed,
        Boolean c2cAllowed
) {}
