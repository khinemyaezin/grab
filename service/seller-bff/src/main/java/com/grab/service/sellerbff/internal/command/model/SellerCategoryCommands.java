package com.grab.service.sellerbff.internal.command.model;

import com.grab.service.sellerbff.port.outbound.SellerCategoryOutboundPort.CategoryOutboundResult;
import com.grab.framework.cqrs.command.Command;

public final class SellerCategoryCommands {

    private SellerCategoryCommands() {}

    public record SaveSellerCategoryCommand(
            String name,
            String parentId,
            Boolean active,
            Boolean listingAllowed,
            String listingRestriction
    ) implements Command<CategoryOutboundResult> {}

    public record DeleteSellerCategoryCommand(
            String categoryId
    ) implements Command<Void> {}
}
