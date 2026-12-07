package com.grab.service.contract.event.workflow.sellableproduct;

import java.util.List;

public record PublishTargetsStepRequest(
        String merchantId,
        String productId,
        List<CreateSellableProductResult.PublishedTarget> targets
) {}
