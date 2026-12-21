package com.merchant.domain.policy;

import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.valueobject.StorefrontSlug;

import java.time.Duration;
import java.util.Locale;
import java.util.Set;

public final class StorefrontSlugPolicy {
    public static final Duration COOLDOWN_DURATION = Duration.ofDays(30);
    public static final Set<String> RESERVED_SLUGS = Set.of(
            "admin",
            "api",
            "login",
            "logout",
            "cart",
            "checkout",
            "orders",
            "search",
            "marketplace",
            "s",
            "static",
            "assets"
    );

    public boolean isReserved(String slug) {
        if (slug == null || slug.isBlank()) {
            return false;
        }
        return RESERVED_SLUGS.contains(slug.trim().toLowerCase(Locale.ROOT));
    }

    public void requireNotReserved(StorefrontSlug slug) {
        if (isReserved(slug.value())) {
            throw new MerchantDomainException(
                    new MerchantDomainError.ReservedSlug(slug.value()),
                    "Storefront slug is reserved"
            );
        }
    }

    public void requireAvailable(
            StorefrontSlug slug,
            boolean usedByOtherStorefront,
            boolean blockedByOtherCooldown
    ) {
        if (usedByOtherStorefront) {
            throw new MerchantDomainException(
                    new MerchantDomainError.DuplicateSlug(slug.value()),
                    "Storefront slug is already used"
            );
        }
        if (blockedByOtherCooldown) {
            throw new MerchantDomainException(
                    new MerchantDomainError.SlugInCooldown(slug.value()),
                    "Storefront slug is temporarily reserved"
            );
        }
    }
}
