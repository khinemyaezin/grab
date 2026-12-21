package com.grab.service.contract.event.channel.saleschannel;

import com.grab.framework.domain.Event;

import java.time.Instant;

public record SalesChannelCreatedIntegrationEvent(
        String salesChannelId,
        String name,
        String type,
        String owner,
        String merchantId,
        String status,
        String defaultRegionId,
        String defaultCurrencyCode,
        Instant occurredAt,
        int version
) implements Event {
}

