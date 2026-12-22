package com.grab.service.contract.event.channel.saleschannel;

import com.grab.framework.domain.Event;

import java.time.Instant;

public record MerchantWebsiteChannelEnabledIntegrationEvent(
        String salesChannelId,
        String merchantId,
        Instant occurredAt,
        int version
) implements Event {
}
