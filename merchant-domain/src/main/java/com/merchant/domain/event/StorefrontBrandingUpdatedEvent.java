package com.merchant.domain.event;

import com.grab.framework.domain.Event;
import com.grab.framework.id.Id;
import com.merchant.domain.valueobject.StorefrontBranding;
import com.merchant.domain.valueobject.StorefrontName;
import com.merchant.domain.valueobject.StorefrontSlug;

import java.time.Instant;
import java.util.Objects;

public record StorefrontBrandingUpdatedEvent(
        Id storefrontId,
        Id merchantId,
        StorefrontName previousName,
        StorefrontName name,
        StorefrontSlug previousSlug,
        StorefrontSlug slug,
        StorefrontBranding branding,
        long aggregateVersion,
        Instant occurredAt
) implements Event {
    public StorefrontBrandingUpdatedEvent {
        Objects.requireNonNull(storefrontId, "storefrontId is required");
        Objects.requireNonNull(merchantId, "merchantId is required");
        Objects.requireNonNull(previousName, "previousName is required");
        Objects.requireNonNull(name, "name is required");
        Objects.requireNonNull(previousSlug, "previousSlug is required");
        Objects.requireNonNull(slug, "slug is required");
        Objects.requireNonNull(branding, "branding is required");
        Objects.requireNonNull(occurredAt, "occurredAt is required");
    }
}
