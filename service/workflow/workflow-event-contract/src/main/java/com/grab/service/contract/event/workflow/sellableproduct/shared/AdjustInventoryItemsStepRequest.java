package com.grab.service.contract.event.workflow.sellableproduct.shared;

import java.util.List;

public record AdjustInventoryItemsStepRequest(
        String merchantId,
        String actorId,
        List<AdjustLine> lines
) {

    public record AdjustLine(
            String inventoryItemId,
            int newOnHandQuantity,
            String reason
    ) {}
}
