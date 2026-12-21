package com.merchant.domain.valueobject;

import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;

public record StorefrontBio(String value) {
    public static final int MAX_LENGTH = 500;

    public StorefrontBio {
        if (value != null) {
            String trimmed = value.trim();
            if (trimmed.isEmpty()) {
                value = null;
            } else if (trimmed.length() > MAX_LENGTH) {
                throw new MerchantDomainException(
                        new MerchantDomainError.InvalidField("bio"),
                        "Storefront bio must not exceed " + MAX_LENGTH + " characters"
                );
            } else {
                value = trimmed;
            }
        }
    }

    public static StorefrontBio ofNullable(String raw) {
        return raw == null || raw.isBlank() ? null : new StorefrontBio(raw);
    }
}
