package com.catalog.domain.valueobject;

import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;

public record ConditionNote(String value) {

    public static final int MAX_LENGTH = 500;

    public ConditionNote {
        if (value == null) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.InvalidConditionNote(MAX_LENGTH),
                    "Condition note must not be null."
            );
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_LENGTH) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.InvalidConditionNote(MAX_LENGTH),
                    "Condition note must be non-blank and at most " + MAX_LENGTH + " characters."
            );
        }
        value = trimmed;
    }

    public static ConditionNote ofNullable(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return new ConditionNote(trimmed);
    }

    public static String normalizeNullable(String raw) {
        ConditionNote note = ofNullable(raw);
        return note == null ? null : note.value();
    }
}
