package com.catalog.application.model.write;

import java.util.List;

public record PublishProductTargetsResult(
        List<PublishedTarget> publishedTargets,
        List<PublishedTarget> newlyPublishedTargets
) {

    public PublishProductTargetsResult(List<PublishedTarget> publishedTargets) {
        this(publishedTargets, publishedTargets);
    }

    public record PublishedTarget(
            String variantId,
            String salesChannelId
    ) {}
}
