package com.grab.service.contract.event.workflow.sellableproduct.create;

import java.util.List;

public record CreateInventoryItemsStepRequest(
        String merchantId,
        String actorId,
        List<InventoryItemLine> lines
) {

    public record InventoryItemLine(
            String variantId,
            String sku,
            String locationId,
            int initialQuantity,
            Integer safetyStock,
            Integer reorderPoint,
            Integer reorderQuantity,
            Integer maxStock
    ) {}
}
