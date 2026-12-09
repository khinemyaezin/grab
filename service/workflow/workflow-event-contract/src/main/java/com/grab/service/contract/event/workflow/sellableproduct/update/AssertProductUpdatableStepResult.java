package com.grab.service.contract.event.workflow.sellableproduct.update;

import java.util.List;

public record AssertProductUpdatableStepResult(
        String productId,
        String currentStatus,
        List<VariantTrackingInfo> variants
) {

    public record VariantTrackingInfo(
            String variantId,
            String sku,
            boolean manageInventory
    ) {}
}
