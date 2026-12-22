package com.grab.service.sellerbff.internal.query.model;

import com.grab.framework.cqrs.query.Query;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public final class SellerQuickListingQueries {

    private SellerQuickListingQueries() {}

    public record GetQuickListingContextQuery(
            String merchantId
    ) implements Query<QuickListingContextResult> {}

    public record GetQuickListingQuery(
            String merchantId,
            String productId
    ) implements Query<Optional<QuickListingDetailResult>> {}

    public record QuickListingContextResult(
            String provisioningReadiness,
            String currencyCode,
            int currencyScale,
            String defaultRegionName,
            String websiteSalesChannelId,
            String storefrontSlug,
            String publicStorePath,
            String homeDispatchLocationId,
            boolean homeDispatchRouted
    ) {}

    public record QuickListingDetailResult(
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
            List<QuickListingMediaResult> medias
    ) {}

    public record QuickListingMediaResult(
            String id,
            String storageKey,
            String url,
            String contentType,
            int rank
    ) {}
}
