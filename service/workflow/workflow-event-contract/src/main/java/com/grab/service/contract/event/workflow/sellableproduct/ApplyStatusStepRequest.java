package com.grab.service.contract.event.workflow.sellableproduct;

public record ApplyStatusStepRequest(
        String merchantId,
        String productId,
        String status
) {}
