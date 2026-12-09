package com.grab.service.contract.event.workflow.sellableproduct.updatevariant;

public record UpdateVariantStepResult(
        String productId,
        String variantId,
        String sku,
        String status,
        String previousSku,
        boolean previousManageInventory
) {

    public UpdateVariantStepResult(String productId, String variantId, String sku, String status) {
        this(productId, variantId, sku, status, sku, false);
    }
}
