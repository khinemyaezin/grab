package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response;

public record QuickListingContextResponse(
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
