package com.catalog.domain.valueobject;

public enum ListingCondition {
    NEW,
    USED,
    REFURBISHED;

    public boolean requiresConditionNote() {
        return this == USED || this == REFURBISHED;
    }

    public static ListingCondition defaultIfNull(ListingCondition condition) {
        return condition == null ? NEW : condition;
    }
}
