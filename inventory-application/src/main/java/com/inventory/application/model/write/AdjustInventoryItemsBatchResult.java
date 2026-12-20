package com.inventory.application.model.write;

import java.util.List;

public record AdjustInventoryItemsBatchResult(
        List<String> inventoryItemIds
) {}
