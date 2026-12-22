package com.merchant.domain.enums;

import java.util.Locale;
import java.util.Optional;

public enum MerchantType {
    FIRST_PARTY_RETAILER,
    THIRD_PARTY,
    C2C_SELLER;

    public static Optional<MerchantType> fromCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        String trimmed = code.trim();
        String normalized = trimmed.toUpperCase(Locale.ROOT);
        for (MerchantType candidate : values()) {
            if (candidate.name().equals(normalized)) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    public boolean requiresBusinessRegistration() {
        return switch (this) {
            case FIRST_PARTY_RETAILER, THIRD_PARTY -> true;
            case C2C_SELLER -> false;
        };
    }

    public boolean supportsSellerOnboarding() {
        return switch (this) {
            case THIRD_PARTY, C2C_SELLER -> true;
            case FIRST_PARTY_RETAILER -> false;
        };
    }

    public boolean requiresRegisteredAddress() {
        return this == C2C_SELLER;
    }

    public boolean requiresHomeDispatch() {
        return this == C2C_SELLER;
    }

    public boolean supportsStaffManagement() {
        return this != C2C_SELLER;
    }
}
