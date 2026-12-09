package com.grab.service.contract.event.workflow.sellableproduct.shared;

import java.util.List;

public record UnpublishTargetsUndo(
        String merchantId,
        String productId,
        List<PublishedTarget> targets
) {}
