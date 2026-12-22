package com.catalog.domain.policy;

import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;
import com.catalog.domain.valueobject.ConditionNote;
import com.catalog.domain.valueobject.ListingCondition;

public final class ListingConditionPolicy {

    private ListingConditionPolicy() {
    }

    public static void validate(ListingCondition condition, ConditionNote conditionNote) {
        if (condition == null) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.ListingConditionRequired(),
                    "Item condition is required."
            );
        }
        if (condition.requiresConditionNote() && conditionNote == null) {
            String conditionName = condition.name();
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.ConditionNoteRequired(conditionName),
                    "Condition note is required when item condition is " + conditionName + "."
            );
        }
    }
}
