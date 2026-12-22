package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record QuickListingDetailResponse(
        boolean quickListingSupported,
        String productId,
        long productVersion,
        String variantId,
        long variantVersion,
        String sku,
        String title,
        String categoryId,
        String categoryName,
        String condition,
        String conditionNote,
        String description,
        String barcode,
        BigDecimal priceAmount,
        String currencyCode,
        int currencyScale,
        int quantity,
        String inventoryItemId,
        String homeDispatchLocationId,
        String websiteSalesChannelId,
        String status,
        String slug,
        String publicStorePath,
        List<ProductResponse.Media> medias
) {}
