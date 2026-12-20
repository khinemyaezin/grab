package com.grab.service.contract.event.workflow.sellableproduct.updatevariant;

import java.util.List;

public record AssertVariantUpdatableStepResult(
        String productId,
        String variantId,
        String currentSku,
        boolean currentManageInventory,
        List<String> publishedSalesChannelIds
) {}
