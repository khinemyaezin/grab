package com.catalog.domain.valueobject;

import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;

import java.util.Locale;

public record Sku(String value) {

    public static final int MAX_LENGTH = 100;

    public Sku {
        if (value == null) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.InvalidSku(""),
                    "SKU must not be blank."
            );
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_LENGTH) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.InvalidSku(trimmed),
                    "SKU must be between 1 and " + MAX_LENGTH + " characters."
            );
        }
        value = trimmed;
    }

    public static Sku of(String raw) {
        return new Sku(raw);
    }

    public String normalized() {
        return value.toLowerCase(Locale.ROOT);
    }

    public boolean sameAs(Sku other) {
        if (other == null) {
            return false;
        }
        return normalized().equals(other.normalized());
    }
}

