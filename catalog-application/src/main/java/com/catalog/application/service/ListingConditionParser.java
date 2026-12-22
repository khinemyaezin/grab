package com.catalog.application.service;

import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;
import com.catalog.domain.valueobject.ListingCondition;

import java.util.Locale;

final class ListingConditionParser {

    private ListingConditionParser() {
    }

    static ListingCondition parseOrDefault(String rawCondition, ListingCondition defaultCondition) {
        if (rawCondition == null || rawCondition.isBlank()) {
            return defaultCondition;
        }
        String normalized = rawCondition.trim().toUpperCase(Locale.ROOT);
        try {
            return ListingCondition.valueOf(normalized);
        } catch (IllegalArgumentException exception) {
            throw new CatalogServiceException(
                    new CatalogServiceError.InvalidEnumValue(ListingCondition.class.getSimpleName(), rawCondition)
            );
        }
    }
}
