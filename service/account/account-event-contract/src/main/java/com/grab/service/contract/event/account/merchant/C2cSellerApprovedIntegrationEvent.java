package com.grab.service.contract.event.account.merchant;

import com.grab.framework.domain.Event;

import java.time.Instant;

public record C2cSellerApprovedIntegrationEvent(
        String merchantId,
        String addressLine1,
        String addressLine2,
        String addressCity,
        String addressRegion,
        String addressPostalCode,
        String addressCountryCode,
        Instant occurredAt,
        int version
) implements Event {
}
