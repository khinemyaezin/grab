package com.inventory.application.model.write;

import com.grab.framework.cqrs.command.Command;

public record ProvisionHomeDispatchLocationCommand(
        String merchantId,
        String addressLine1,
        String addressLine2,
        String addressCity,
        String addressRegion,
        String addressPostalCode,
        String addressCountryCode,
        String websiteSalesChannelId
) implements Command<HomeDispatchResult> {
}
