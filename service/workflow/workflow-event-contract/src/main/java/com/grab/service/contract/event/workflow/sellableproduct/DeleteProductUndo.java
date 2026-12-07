package com.grab.service.contract.event.workflow.sellableproduct;

public record DeleteProductUndo(
        String merchantId,
        String productId
) {}
