package com.merchant.application.model.write;

import com.grab.framework.cqrs.command.Command;

import java.time.Instant;

public record PurgeExpiredStorefrontSlugCooldownsCommand(
        Instant now,
        int batchSize
) implements Command<Integer> {
}
