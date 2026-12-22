package com.inventory.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;
import com.inventory.domain.enums.AdjustmentReason;

import java.util.List;

public record AdjustInventoryItemsBatchCommand(
        Id merchantId,
        Id actorId,
        String scopeKey,
        String scopeId,
        List<Line> lines
) implements Command<AdjustInventoryItemsBatchResult> {

    public record Line(
            Id inventoryItemId,
            String variantId,
            String sku,
            Id locationId,
            int newOnHandQuantity,
            AdjustmentReason reason
    ) {}
}
