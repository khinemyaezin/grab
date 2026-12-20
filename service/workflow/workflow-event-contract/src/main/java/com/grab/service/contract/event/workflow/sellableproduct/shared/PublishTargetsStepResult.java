package com.grab.service.contract.event.workflow.sellableproduct.shared;

import java.util.List;

public record PublishTargetsStepResult(
        List<PublishedTarget> publishedTargets,
        List<PublishedTarget> newlyPublishedTargets
) {

    public PublishTargetsStepResult(List<PublishedTarget> publishedTargets) {
        this(publishedTargets, publishedTargets);
    }
}
