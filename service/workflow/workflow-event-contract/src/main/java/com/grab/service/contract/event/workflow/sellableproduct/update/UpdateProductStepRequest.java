package com.grab.service.contract.event.workflow.sellableproduct.update;

public record UpdateProductStepRequest(
        String merchantId,
        String productId,
        UpdateSellableProductInput.ProductInput product
) {}
