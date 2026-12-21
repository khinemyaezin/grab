package com.grab.service.contract.event.workflow.sellableproduct.update;

public record AssertProductUpdatableStepRequest(
        String merchantId,
        String productId,
        String categoryId,
        String targetStatus,
        Long expectedProductVersion
) {
}
