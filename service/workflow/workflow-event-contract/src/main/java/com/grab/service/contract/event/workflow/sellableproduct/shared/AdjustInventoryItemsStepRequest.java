package com.grab.service.contract.event.workflow.sellableproduct.shared;

import java.util.List;

public record AdjustInventoryItemsStepRequest(
        String merchantId,
        String actorId,
        List<AdjustLine> lines
) {

    public record AdjustLine(
            String inventoryItemId,
            String variantId,
            String sku,
            String locationId,
            int newOnHandQuantity,
            String reason
    ) {}
}
