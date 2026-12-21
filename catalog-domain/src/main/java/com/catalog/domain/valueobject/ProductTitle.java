package com.catalog.domain.valueobject;

import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;

public record ProductTitle(String value) {

    public static final int MAX_LENGTH = 255;

    public ProductTitle {
        if (value == null) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.InvalidProductTitle(),
                    "Product title must not be blank."
            );
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_LENGTH) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.InvalidProductTitle(),
                    "Product title must be between 1 and " + MAX_LENGTH + " characters."
            );
        }
        value = trimmed;
    }

    public static ProductTitle of(String raw) {
        return new ProductTitle(raw);
    }
}

