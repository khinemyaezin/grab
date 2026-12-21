package com.grab.service.contract.event.account.merchant;

import com.grab.framework.domain.Event;

import java.time.Instant;
import java.util.List;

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
        List<String> replacedMediaKeys,
        long aggregateVersion,
        Instant occurredAt
) implements Event {
    public StorefrontBrandingUpdatedIntegrationEvent {
        replacedMediaKeys = replacedMediaKeys == null ? List.of() : List.copyOf(replacedMediaKeys);
    }
}
