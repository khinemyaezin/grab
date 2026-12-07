package com.catalog.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

import java.util.List;

public record PublishProductTargetsCommand(
        Id merchantId,
        Id productId,
        List<Target> targets
) implements Command<PublishProductTargetsResult> {

    public record Target(
            Id variantId,
            Id salesChannelId
    ) {}
}
