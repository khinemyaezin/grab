package com.grab.service.workflow.internal.definition.sellableproduct.shared;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class SellableProductInputRules {

    public static final int MAX_CONDITION_NOTE_LENGTH = 500;
    private static final Set<String> ALLOWED_CONDITIONS = Set.of("NEW", "USED", "REFURBISHED");
    private static final Set<String> NOTE_REQUIRED_CONDITIONS = Set.of("USED", "REFURBISHED");
    private static final Pattern BARCODE_PATTERN = Pattern.compile("^([0-9]{8}|[0-9]{12,14}|[0-9]{9}[0-9X])$");

    private SellableProductInputRules() {
    }

    public static void validateConditionAndNote(String rawCondition, String rawConditionNote) {
        if (rawCondition == null || rawCondition.isBlank()) {
            throw new IllegalArgumentException("product.condition must not be blank");
        }
        String normalizedCondition = rawCondition.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_CONDITIONS.contains(normalizedCondition)) {
            throw new IllegalArgumentException("Unsupported product.condition: " + rawCondition);
        }
        if (rawConditionNote != null && rawConditionNote.trim().length() > MAX_CONDITION_NOTE_LENGTH) {
            throw new IllegalArgumentException(
                    "product.conditionNote must not exceed " + MAX_CONDITION_NOTE_LENGTH + " characters"
            );
        }
        if (NOTE_REQUIRED_CONDITIONS.contains(normalizedCondition)
                && (rawConditionNote == null || rawConditionNote.isBlank())) {
            throw new IllegalArgumentException(
                    "product.conditionNote is required for " + normalizedCondition + " items"
            );
        }
    }

    public static void validateBarcode(String rawBarcode, String fieldName) {
        if (rawBarcode == null || rawBarcode.isBlank()) {
            return;
        }
        String normalizedBarcode = rawBarcode.trim().toUpperCase(Locale.ROOT);
        boolean matches = BARCODE_PATTERN.matcher(normalizedBarcode).matches();
        if (!matches) {
            throw new IllegalArgumentException(fieldName + " must be a valid UPC, EAN, GTIN, or ISBN barcode");
        }
    }

    public static void validatePositivePrice(BigDecimal amount, String fieldName) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than zero");
        }
    }
}
