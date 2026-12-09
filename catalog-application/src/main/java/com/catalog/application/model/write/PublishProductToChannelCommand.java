package com.catalog.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

public record PublishProductToChannelCommand(
        Id merchantId,
        Id productId,
        Id variantId,
        Id salesChannelId,
        boolean bypassStatusCheck
) implements Command<PublishProductToChannelResult> {

    public PublishProductToChannelCommand(
            Id merchantId,
            Id productId,
            Id variantId,
            Id salesChannelId
    ) {
        this(merchantId, productId, variantId, salesChannelId, false);
    }
}
