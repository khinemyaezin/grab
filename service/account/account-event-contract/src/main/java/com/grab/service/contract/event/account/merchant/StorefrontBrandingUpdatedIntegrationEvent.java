package com.grab.service.contract.event.account.merchant;

import com.grab.framework.domain.Event;

import java.time.Instant;

public record StorefrontBrandingUpdatedIntegrationEvent(
        String storefrontId,
        String merchantId,
        String previousName,
        String name,
        String previousSlug,
        String slug,
        String bio,
        String logoUrl,
        String bannerUrl,
        long aggregateVersion,
        Instant occurredAt
) implements Event {
}
