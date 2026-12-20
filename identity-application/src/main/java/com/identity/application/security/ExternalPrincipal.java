package com.identity.application.security;

import com.grab.security.core.AccessContext;

import java.util.Objects;
import java.util.Set;

public record ExternalPrincipal(
        String issuer,
        String subject,
        String email,
        Set<String> entitlements,
        AccessContext accessContext,
        Long authenticationVersion
) {
    public ExternalPrincipal(
            String issuer,
            String subject,
            String email,
            Set<String> entitlements
    ) {
        this(issuer, subject, email, entitlements, null, null);
    }

    public ExternalPrincipal(
            String issuer,
            String subject,
            String email,
            Set<String> entitlements,
            AccessContext accessContext
    ) {
        this(issuer, subject, email, entitlements, accessContext, null);
    }

    public ExternalPrincipal {
        Objects.requireNonNull(issuer, "issuer is required");
        Objects.requireNonNull(subject, "subject is required");
        email = Objects.requireNonNull(email, "email is required");
        entitlements = Set.copyOf(Objects.requireNonNull(entitlements, "entitlements are required"));
        if (authenticationVersion != null && authenticationVersion < 0) {
            throw new IllegalArgumentException("authenticationVersion must not be negative");
        }
    }
}
