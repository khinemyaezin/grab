package com.catalog.application.model.read;

import com.grab.framework.cqrs.query.Query;

public record AssertVariantUpdatableQuery(
        String merchantId,
        String productId,
        String variantId,
        String targetSku
) implements Query<AssertVariantUpdatableResult> {}
