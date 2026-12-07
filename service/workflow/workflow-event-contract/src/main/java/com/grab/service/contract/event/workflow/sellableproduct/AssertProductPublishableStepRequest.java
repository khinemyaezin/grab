package com.grab.service.contract.event.workflow.sellableproduct;

public record AssertProductPublishableStepRequest(
        String merchantId,
        String productId
) {}
