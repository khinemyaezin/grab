package com.grab.service.contract.event.workflow.sellableproduct.shared;

import java.util.List;

public record UnpublishTargetsStepRequest(
        String merchantId,
        String productId,
        List<PublishedTarget> targets
) {}
