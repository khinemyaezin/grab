package com.catalog.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

import java.util.List;

public record PublishProductTargetsCommand(
        Id merchantId,
        Id productId,
        List<Target> targets,
        boolean bypassStatusCheck
) implements Command<PublishProductTargetsResult> {

    public PublishProductTargetsCommand(
            Id merchantId,
            Id productId,
            List<Target> targets
    ) {
        this(merchantId, productId, targets, false);
    }

    public record Target(
            Id variantId,
            Id salesChannelId
    ) {}
}
