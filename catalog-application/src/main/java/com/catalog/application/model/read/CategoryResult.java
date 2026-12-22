package com.catalog.application.model.read;

import com.catalog.domain.valueobject.ListingRestriction;

public record CategoryResult(
        String id,
        String name,
        String parentId,
        boolean active,
        boolean listingAllowed,
        ListingRestriction listingRestriction
) {
    public CategoryResult {
        listingRestriction = ListingRestriction.defaultIfNull(listingRestriction);
    }
}
