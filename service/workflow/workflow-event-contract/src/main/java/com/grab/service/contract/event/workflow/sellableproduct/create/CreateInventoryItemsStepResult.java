package com.grab.service.contract.event.workflow.sellableproduct.create;

import java.util.List;

public record CreateInventoryItemsStepResult(
        List<String> inventoryItemIds
) {}
