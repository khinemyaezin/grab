package com.merchant.domain.event;

import java.time.Instant;

public record MerchantApprovedEvent(
        String merchantId,
        String merchantType,
        String merchantName,
        String applicantUserId,
        String status,
        String actorId,
        long aggregateVersion,
        Instant occurredAt,
        String primaryMarketCountryCode,
        String addressLine1,
        String addressLine2,
        String addressCity,
        String addressRegion,
        String addressPostalCode,
        String addressCountryCode
) implements MerchantLifecycleEvent {
}
