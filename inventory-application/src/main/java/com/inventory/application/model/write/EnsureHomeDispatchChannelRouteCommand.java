package com.inventory.application.model.write;

import com.grab.framework.cqrs.command.Command;

public record EnsureHomeDispatchChannelRouteCommand(
        String merchantId,
        String salesChannelId
) implements Command<HomeDispatchResult> {
}
