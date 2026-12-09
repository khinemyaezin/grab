package com.grab.service.contract.event.workflow.sellableproduct.create;

public record ApplyStatusStepRequest(
        String merchantId,
        String productId,
        String status
) {}
