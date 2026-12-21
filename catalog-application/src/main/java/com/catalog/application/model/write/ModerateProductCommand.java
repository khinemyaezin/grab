package com.catalog.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

public record ModerateProductCommand(
        Id merchantId,
        Id productId,
        String action,
        String reason,
        String targetStatus
) implements Command<ModerateProductResult> {
}
