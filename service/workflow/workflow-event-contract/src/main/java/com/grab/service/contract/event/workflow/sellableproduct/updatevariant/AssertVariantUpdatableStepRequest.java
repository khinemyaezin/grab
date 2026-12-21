package com.grab.service.contract.event.workflow.sellableproduct.updatevariant;

public record AssertVariantUpdatableStepRequest(
        String merchantId,
        String productId,
        String variantId,
        String targetSku,
        Long expectedProductVersion,
        Long expectedVariantVersion
) {
}
