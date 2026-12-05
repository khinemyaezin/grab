package com.grab.service.contract.event.merchandising.inventory;

import com.grab.framework.domain.Event;

import java.time.Instant;

public record LocationDisplayChangedIntegrationEvent(
        String locationId,
        String name,
        String code,
        Instant occurredAt,
        int version
) implements Event {
}
