package com.catalog.domain.policy;

import com.catalog.domain.aggregate.Category;
import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;
import com.catalog.domain.valueobject.ListingCapability;

import java.util.Set;

public final class CategoryEligibilityPolicy {

    private CategoryEligibilityPolicy() {
    }

    public static void validate(Category category, Set<ListingCapability> capabilities) {
        String categoryId = category.getId().getValue();
        if (!category.isActive() || !category.isListingAllowed()) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.CategoryListingProhibited(categoryId),
                    "Category is not available for listing."
            );
        }
        if (!category.isLeaf()) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.CategoryNotLeaf(categoryId),
                    "Category must be a leaf category."
            );
        }
        if (category.isRestricted()
                && (capabilities == null || !capabilities.contains(ListingCapability.RESTRICTED_CATEGORY_LISTING))) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.CategoryListingRestricted(categoryId),
                    "Category requires restricted-category listing capability."
            );
        }
    }
}
