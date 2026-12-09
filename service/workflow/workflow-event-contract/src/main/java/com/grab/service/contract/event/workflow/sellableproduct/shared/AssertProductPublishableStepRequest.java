package com.grab.service.contract.event.workflow.sellableproduct.shared;

public record AssertProductPublishableStepRequest(
        String merchantId,
        String productId
) {}
