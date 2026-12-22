package com.grab.discovery.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

import java.time.Instant;

public record SyncDiscoveryMerchantProfileCommand(
        Id merchantId,
        String sellerType,
        Instant occurredAt
) implements Command<Void> {
}
