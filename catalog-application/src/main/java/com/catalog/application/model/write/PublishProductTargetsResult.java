package com.catalog.application.model.write;

import java.util.List;

public record PublishProductTargetsResult(
        List<PublishedTarget> publishedTargets
) {

    public record PublishedTarget(
            String variantId,
            String salesChannelId
    ) {}
}
