package com.inventory.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

import java.util.List;

public record CreateInventoryItemsBatchCommand(
        Id merchantId,
        Id actorId,
        List<Line> lines
) implements Command<CreateInventoryItemsBatchResult> {

    public record Line(
            String variantId,
            String sku,
            Id locationId,
            int initialQuantity,
            Integer safetyStock,
            Integer reorderPoint,
            Integer reorderQuantity,
            Integer maxStock
    ) {}
}
