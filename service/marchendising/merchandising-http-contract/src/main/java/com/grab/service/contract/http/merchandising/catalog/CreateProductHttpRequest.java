package com.grab.service.contract.http.merchandising.catalog;

import java.util.List;

public record CreateProductHttpRequest(
        String merchantId,
        String name,
        String categoryId,
        String condition,
        String conditionNote,
        String slug,
        String status,
        List<CreateVariantHttpRequest> variants
) {
    public record CreateVariantHttpRequest(
            String sku,
            String barcode,
            boolean manageInventory
    ) {
    }
}
