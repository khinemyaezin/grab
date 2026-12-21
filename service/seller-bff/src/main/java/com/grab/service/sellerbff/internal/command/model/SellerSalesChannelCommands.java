package com.grab.service.sellerbff.internal.command.model;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;
import com.grab.service.sellerbff.port.outbound.SellerSalesChannelOutboundPort.PublishableKeyOutboundResult;

public final class SellerSalesChannelCommands {

    private SellerSalesChannelCommands() {}

    public record CreateSellerPublishableKeyCommand(
            Id salesChannelId,
            String label
    ) implements Command<PublishableKeyOutboundResult> {}

    public record RevokeSellerPublishableKeyCommand(
            Id salesChannelId,
            Id keyId
    ) implements Command<Void> {}
}
