package com.grab.service.contract.event.workflow.sellableproduct.shared;

import java.util.List;

public record AdjustInventoryItemsStepResult(
        List<String> inventoryItemIds
) {}
