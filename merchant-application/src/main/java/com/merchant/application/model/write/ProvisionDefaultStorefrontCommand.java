package com.merchant.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

import java.time.Instant;

public record ProvisionDefaultStorefrontCommand(
        Id merchantId,
        String merchantType,
        int attempt,
        String fallbackSuffix,
        Instant occurredAt
) implements Command<ProvisionDefaultStorefrontResult> {
}
