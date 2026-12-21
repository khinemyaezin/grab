package com.catalog.domain.valueobject;

import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;

import java.util.Locale;
import java.util.regex.Pattern;

public record ProductSlug(String value) {

    public static final int MAX_LENGTH = 255;
    private static final Pattern VALID_PATTERN = Pattern.compile("^[a-z0-9]+(?:-[a-z0-9]+)*$");

    public ProductSlug {
        if (value == null) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.InvalidProductSlug(""),
                    "Product slug must not be blank."
            );
        }
        String trimmed = value.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty() || trimmed.length() > MAX_LENGTH || !VALID_PATTERN.matcher(trimmed).matches()) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.InvalidProductSlug(trimmed),
                    "Product slug must be URL-safe lowercase alphanumeric separated by hyphens."
            );
        }
        value = trimmed;
    }

    public static ProductSlug of(String raw) {
        return new ProductSlug(raw);
    }

    public static ProductSlug fromTitle(ProductTitle title) {
        return fromRaw(title.value());
    }

    public static ProductSlug fromRaw(String raw) {
        if (raw == null) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.InvalidProductSlug(""),
                    "Product slug must not be blank."
            );
        }
        String lower = raw.trim().toLowerCase(Locale.ROOT);
        String hyphenated = lower.replaceAll("[^a-z0-9]+", "-");
        String cleaned = hyphenated.replaceAll("(^-+)|(-+$)", "");
        if (cleaned.length() > MAX_LENGTH) {
            cleaned = cleaned.substring(0, MAX_LENGTH).replaceAll("-+$", "");
        }
        return new ProductSlug(cleaned);
    }
}

