package com.grab.service.contract.event.workflow.sellableproduct;

import java.util.List;

public record CreateInventoryItemsStepResult(
        List<String> inventoryItemIds
) {}
