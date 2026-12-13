package com.grab.security.core.scope;

import java.util.Locale;
import java.util.Objects;

public record ScopeBinding(String scopeKey, String scopeId) {

    public ScopeBinding {
        Objects.requireNonNull(scopeKey, "scopeKey is required");
        Objects.requireNonNull(scopeId, "scopeId is required");
        String trimmedKey = scopeKey.trim();
        if (trimmedKey.isEmpty()) {
            throw new IllegalArgumentException("scopeKey must not be blank");
        }
        String trimmedId = scopeId.trim();
        if (trimmedId.isEmpty()) {
            throw new IllegalArgumentException("scopeId must not be blank");
        }
        scopeKey = trimmedKey.toLowerCase(Locale.ROOT);
        scopeId = trimmedId;
    }
}
