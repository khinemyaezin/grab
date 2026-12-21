package com.catalog.application.model.read;

import com.grab.framework.cqrs.query.Query;

public record AssertProductUpdatableQuery(
        String merchantId,
        String productId,
        String categoryId,
        String targetStatus,
        Long expectedProductVersion
) implements Query<AssertProductUpdatableResult> {
}
