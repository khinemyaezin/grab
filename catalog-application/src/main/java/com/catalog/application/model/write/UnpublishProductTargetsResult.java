package com.catalog.application.model.write;

import java.util.List;

public record UnpublishProductTargetsResult(
        List<UnpublishedTarget> unpublishedTargets
) {

    public record UnpublishedTarget(
            String variantId,
            String salesChannelId
    ) {}
}
