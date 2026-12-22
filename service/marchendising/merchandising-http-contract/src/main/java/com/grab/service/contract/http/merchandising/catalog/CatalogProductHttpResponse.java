package com.grab.service.contract.http.merchandising.catalog;

import java.util.List;

public record CatalogProductHttpResponse(
        String id,
        String name,
        String categoryId,
        String categoryName,
        Category category,
        String condition,
        String conditionNote,
        String status,
        String slug,
        long version,
        List<Description> descriptions,
        List<Media> medias,
        List<CatalogVariantHttpResponse> variants,
        List<VariantType> variantTypes
) {
    public record Category(
            String id,
            String name
    ) {}

    public record Description(
            String id,
            String name,
            String title,
            String description
    ) {}

    public record Media(
            String id,
            String storageKey,
            String url,
            String contentType,
            int rank
    ) {}

    public record VariantType(
            String typeId,
            String typeName,
            List<VariantOption> options
    ) {}

    public record VariantOption(
            String optionId,
            String optionName
    ) {}
}
