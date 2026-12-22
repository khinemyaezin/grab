package com.catalog.application.model.read;

import com.catalog.domain.valueobject.ListingRestriction;

public record CategoryView(
        String id,
        String name,
        String parentId,
        boolean active,
        boolean listingAllowed,
        ListingRestriction listingRestriction,
        boolean leaf
) {
    public CategoryView {
        listingRestriction = ListingRestriction.defaultIfNull(listingRestriction);
    }
}
