package com.grab.service.contract.http.merchandising.catalog;

import java.util.List;

public record CategoryTreeNodeHttpResponse(
        String id,
        String name,
        String parentId,
        boolean active,
        boolean listingAllowed,
        String listingRestriction,
        List<CategoryTreeNodeHttpResponse> children
) {
}
