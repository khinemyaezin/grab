package com.catalog.application.model.read;

import com.catalog.domain.valueobject.ProductStatus;

public record ProductView(
        String id,
        String name,
        String status,
        String slug,
        String categoryId,
        String merchantId,
        boolean featured,
        String condition,
        String conditionNote
) {
    public ProductView(
            String id,
            String name,
            ProductStatus status,
            String slug,
            String categoryId,
            String merchantId,
            Boolean featured,
            String condition,
            String conditionNote
    ) {
        this(
                id,
                name,
                status != null ? status.name() : null,
                slug,
                categoryId,
                merchantId,
                featured != null && featured,
                condition == null || condition.isBlank() ? "NEW" : condition,
                conditionNote
        );
    }
}
