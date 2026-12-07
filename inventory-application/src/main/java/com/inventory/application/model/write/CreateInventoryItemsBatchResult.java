package com.inventory.application.model.write;

import java.util.List;

public record CreateInventoryItemsBatchResult(
        List<String> inventoryItemIds
) {
}
