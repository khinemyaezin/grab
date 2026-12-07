package com.inventory.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

import java.util.List;

public record DiscontinueInventoryItemsBatchCommand(
        Id merchantId,
        Id actorId,
        List<Id> inventoryItemIds
) implements Command<Void> {
}
