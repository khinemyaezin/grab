package com.grab.service.contract.event.workflow.sellableproduct.updatevariant;

public record UpdateVariantStepResult(
        String productId,
        String variantId,
        String sku,
        String barcode,
        String status,
        String previousSku,
        String previousBarcode,
        boolean previousManageInventory
) {
}
