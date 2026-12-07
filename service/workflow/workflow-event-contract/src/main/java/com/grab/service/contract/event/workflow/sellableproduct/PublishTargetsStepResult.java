package com.grab.service.contract.event.workflow.sellableproduct;

import java.util.List;

public record PublishTargetsStepResult(
        List<CreateSellableProductResult.PublishedTarget> publishedTargets
) {}
