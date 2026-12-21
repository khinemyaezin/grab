package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response;

import java.time.Instant;

public record StorefrontResponse(
        String storefrontId,
        String merchantId,
        String sellerType,
        String merchantStatus,
        String salesChannelId,
        String salesChannelName,
        String currencyCode,
        String name,
        String slug,
        String publicPath,
        String bio,
        String logoStorageKey,
        String logoUrl,
        String bannerStorageKey,
        String bannerUrl,
        String status,
        boolean defaultStorefront,
        String lifecycleReason,
        Instant createdAt,
        Instant updatedAt,
        long version
) {}
