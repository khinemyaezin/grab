package com.merchant.domain.valueobject;

import java.util.Objects;

public record MerchantRole(
        String name
) {
    public static final String MERCHANT_ADMIN = "MERCHANT_ADMIN";

    public MerchantRole {
        Objects.requireNonNull(name, "role name is required");
        String trimmed = name.trim();
        if (trimmed.isBlank()) {
            throw new IllegalArgumentException("role name cannot be blank");
        }
        name = trimmed;
    }

    public static MerchantRole merchantAdmin() {
        return new MerchantRole(MERCHANT_ADMIN);
    }

    public static MerchantRole of(String name) {
        return new MerchantRole(name);
    }

    public boolean isAdmin() {
        return MERCHANT_ADMIN.equalsIgnoreCase(name);
    }

    public boolean canManage(MerchantRole targetRole) {
        if (targetRole == null) {
            return false;
        }
        return this.isAdmin();
    }
}
