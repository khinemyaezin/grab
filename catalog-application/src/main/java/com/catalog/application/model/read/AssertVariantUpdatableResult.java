package com.catalog.application.model.read;

import java.util.List;

public record AssertVariantUpdatableResult(
        String productId,
        String variantId,
        String currentSku,
        boolean currentManageInventory,
        List<String> publishedSalesChannelIds
) {}
