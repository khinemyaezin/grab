package com.grab.service.sellerbff.internal.command.model;

import com.grab.framework.cqrs.command.Command;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.SellerAuthOutboundResult;

public final class SellerIdentityAdminCommands {

    private SellerIdentityAdminCommands() {}

    public record SwitchAccessContextCommand(
            String userId,
            String targetAssignmentId,
            String currentRefreshToken
    ) implements Command<SellerAuthOutboundResult> {}
}
