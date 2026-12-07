package com.grab.service.contract.event.workflow.sellableproduct;

import java.util.List;

public record DiscontinueInventoryUndo(
        String merchantId,
        String actorId,
        List<String> inventoryItemIds
) {}
