package com.grab.service.contract.event.account.merchant;

import com.grab.framework.domain.Event;

import java.time.Instant;

public record StorefrontActivatedIntegrationEvent(
        String storefrontId,
        String merchantId,
        Instant occurredAt,
        int version
) implements Event {
}
