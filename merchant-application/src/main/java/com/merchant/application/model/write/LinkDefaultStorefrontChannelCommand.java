package com.merchant.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

public record LinkDefaultStorefrontChannelCommand(
        Id merchantId,
        Id storefrontId,
        Id salesChannelId
) implements Command<LinkDefaultStorefrontChannelResult> {
}

