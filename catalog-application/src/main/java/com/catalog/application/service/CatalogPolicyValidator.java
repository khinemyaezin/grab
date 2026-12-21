package com.catalog.application.service;

import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;
import com.catalog.domain.aggregate.Category;
import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;

public final class CatalogPolicyValidator {

    private CatalogPolicyValidator() {
    }

    public static void validateCategoryPolicy(Category category) {
        if (!category.isActive() || !category.isListingAllowed()) {
            throw new CatalogServiceException(
                    new CatalogServiceError.CategoryListingProhibited(category.getId().getValue())
            );
        }
        if (!category.isLeaf()) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.CategoryNotLeaf(category.getId().getValue()),
                    "Category must be a leaf category."
            );
        }
    }
}
