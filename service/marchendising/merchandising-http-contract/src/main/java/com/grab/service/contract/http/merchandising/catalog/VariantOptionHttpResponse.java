package com.grab.service.contract.http.merchandising.catalog;

public record VariantOptionHttpResponse(
        String id,
        String name,
        String typeId,
        String typeName
) {}
