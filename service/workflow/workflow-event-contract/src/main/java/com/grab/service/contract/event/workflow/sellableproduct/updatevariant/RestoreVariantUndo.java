package com.grab.service.contract.event.workflow.sellableproduct.updatevariant;

public record RestoreVariantUndo(
        String merchantId,
        String productId,
        String variantId,
        String expectedCurrentSku,
        String previousSku,
        String previousBarcode,
        boolean previousManageInventory
) {
}
