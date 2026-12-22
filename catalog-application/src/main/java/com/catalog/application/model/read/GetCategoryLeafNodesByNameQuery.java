package com.catalog.application.model.read;

import com.catalog.domain.valueobject.ListingRestriction;
import com.grab.framework.cqrs.query.Query;

public record GetCategoryLeafNodesByNameQuery(
        String name,
        ListingRestriction listingRestriction
) implements Query<CategoryLeavesResult> {
}
