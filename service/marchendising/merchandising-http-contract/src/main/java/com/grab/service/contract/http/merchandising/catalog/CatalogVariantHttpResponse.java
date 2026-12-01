package com.grab.service.contract.http.merchandising.catalog;

public record CatalogVariantHttpResponse(
        String id,
        String sku,
        String status,
        String matrixKey,
        boolean manageInventory
) {}
