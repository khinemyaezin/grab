package com.grab.service.contract.event.workflow.sellableproduct.create;

public record DeleteProductUndo(
        String merchantId,
        String productId
) {}
