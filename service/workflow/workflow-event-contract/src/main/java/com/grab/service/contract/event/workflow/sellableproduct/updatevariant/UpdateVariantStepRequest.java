package com.grab.service.contract.event.workflow.sellableproduct.updatevariant;

public record UpdateVariantStepRequest(
        String merchantId,
        String productId,
        String variantId,
        String sku,
        String barcode,
        Boolean manageInventory,
        Long expectedProductVersion,
        Long expectedVariantVersion
) {
}
