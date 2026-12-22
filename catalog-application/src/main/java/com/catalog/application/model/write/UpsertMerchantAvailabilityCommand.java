package com.catalog.application.model.write;

import com.grab.framework.cqrs.command.Command;

import java.time.Instant;

public record UpsertMerchantAvailabilityCommand(
        String merchantId,
        String status,
        String merchantType,
        Instant occurredAt
) implements Command<Void> {
}
