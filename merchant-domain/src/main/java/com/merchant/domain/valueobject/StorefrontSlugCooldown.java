package com.merchant.domain.valueobject;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public record StorefrontSlugCooldown(
        StorefrontSlug slug,
        Instant createdAt,
        Instant expiresAt
) {
    public StorefrontSlugCooldown {
        Objects.requireNonNull(slug, "slug is required");
        Objects.requireNonNull(createdAt, "createdAt is required");
        Objects.requireNonNull(expiresAt, "expiresAt is required");
        if (!expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException("cooldown expiresAt must be after createdAt");
        }
    }

    public static StorefrontSlugCooldown forRenamedSlug(StorefrontSlug slug, Instant now, Duration duration) {
        Objects.requireNonNull(now, "now is required");
        Objects.requireNonNull(duration, "duration is required");
        return new StorefrontSlugCooldown(slug, now, now.plus(duration));
    }

    public boolean isActiveAt(Instant now) {
        return expiresAt.isAfter(now);
    }

    public boolean matches(StorefrontSlug candidate) {
        return slug.equals(candidate);
    }
}
