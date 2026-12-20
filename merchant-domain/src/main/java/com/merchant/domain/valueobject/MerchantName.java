package com.merchant.domain.valueobject;

import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;

public record MerchantName(String legalName, String displayName) {
    public MerchantName {
        legalName = normalizeOptional(legalName);
        displayName = normalizeRequired(displayName, "displayName");
    }

    public static String resolveDisplayName(String candidateDisplayName, String existingDisplayName) {
        if (candidateDisplayName == null || candidateDisplayName.isBlank()) {
            return existingDisplayName;
        }
        return candidateDisplayName.trim();
    }

    private static String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String normalizeRequired(String value, String field) {
        if (value == null || value.isBlank()) {
            MerchantDomainError error = new MerchantDomainError.InvalidField(field);
            throw new MerchantDomainException(error, field + " is required");
        }
        return value.trim();
    }
}
