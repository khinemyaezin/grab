package com.catalog.domain.valueobject;

import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record Barcode(String value) {

    public static final int MAX_LENGTH = 32;
    private static final Pattern BARCODE_PATTERN = Pattern.compile("^([0-9]{8}|[0-9]{12,14}|[0-9]{9}[0-9X])$");

    public Barcode {
        if (value == null) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.InvalidBarcode(""),
                    "Barcode must not be null."
            );
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        Matcher matcher = BARCODE_PATTERN.matcher(normalized);
        if (normalized.isEmpty() || normalized.length() > MAX_LENGTH || !matcher.matches()) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.InvalidBarcode(normalized),
                    "Barcode must be a valid UPC, EAN, GTIN, or ISBN value."
            );
        }
        value = normalized;
    }

    public static Barcode ofNullable(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return new Barcode(trimmed);
    }

    public static String normalizeNullable(String raw) {
        Barcode barcode = ofNullable(raw);
        return barcode == null ? null : barcode.value();
    }
}
