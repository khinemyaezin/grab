package com.merchant.domain.enums;

public enum StorefrontStatus {
    DRAFT,
    ACTIVE,
    SUSPENDED,
    CLOSED;

    public boolean isEditable() {
        return this != CLOSED;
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
