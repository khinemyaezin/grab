package com.grab.service.contract.event.workflow.sellableproduct.shared;

import java.util.List;

public record SyncInventoryItemsStepRequest(
        String merchantId,
        String actorId,
        List<SyncInventoryLine> lines
) {
    public record SyncInventoryLine(
            String variantId,
            String sku,
            String locationId,
            String inventoryItemId,
            String op,
            InventorySyncLineInput.CreateInventoryInput create,
            InventorySyncLineInput.AdjustInventoryInput adjust
    ) {}
}
