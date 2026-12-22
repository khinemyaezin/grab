package com.merchant.domain.enums;

import java.util.Locale;
import java.util.Optional;

public enum StorefrontStatus {
    DRAFT,
    ACTIVE,
    SUSPENDED,
    CLOSED;

    public static Optional<StorefrontStatus> fromCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        String trimmed = code.trim();
        String normalized = trimmed.toUpperCase(Locale.ROOT);
        for (StorefrontStatus candidate : values()) {
            if (candidate.name().equals(normalized)) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    public boolean isEditable() {
        return this != CLOSED;
    }

    public boolean isActive() {
        return this == ACTIVE;
    }

    public boolean isDeactivated() {
        return this == SUSPENDED || this == CLOSED;
    }

    public boolean canActivate() {
        return this == DRAFT;
    }

    public boolean canSuspend() {
        return this == ACTIVE;
    }

    public boolean canReactivate() {
        return this == SUSPENDED;
    }

    public boolean canClose() {
        return this == ACTIVE || this == SUSPENDED;
    }
}
