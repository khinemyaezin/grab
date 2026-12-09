package com.grab.service.contract.event.workflow.sellableproduct.shared;

public record InventorySyncLineInput(
        String sku,
        String locationId,
        String inventoryItemId,
        String op,
        CreateInventoryInput create,
        AdjustInventoryInput adjust
) {
    public record CreateInventoryInput(
            int initialQuantity,
            Integer safetyStock,
            Integer reorderPoint,
            Integer reorderQuantity,
            Integer maxStock
    ) {}

    public record AdjustInventoryInput(
            int newOnHandQuantity,
            String reason
    ) {}
}
