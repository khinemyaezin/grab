package com.catalog.application.model.read;

import com.catalog.domain.valueobject.ListingRestriction;

import java.util.List;

public record CategoryNodeResult(
        String id,
        String name,
        String parentId,
        boolean active,
        boolean listingAllowed,
        ListingRestriction listingRestriction,
        List<CategoryNodeResult> children
) {
    public CategoryNodeResult {
        listingRestriction = ListingRestriction.defaultIfNull(listingRestriction);
        children = children == null ? List.of() : List.copyOf(children);
    }
}
