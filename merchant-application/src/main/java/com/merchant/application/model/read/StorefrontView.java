package com.merchant.application.model.read;

import com.merchant.domain.enums.StorefrontStatus;

import java.time.Instant;

public record StorefrontView(
        String id,
        String merchantId,
        String salesChannelId,
        String name,
        String slug,
        String bio,
        String logoStorageKey,
        String logoUrl,
        String bannerStorageKey,
        String bannerUrl,
        StorefrontStatus status,
        boolean defaultStorefront,
        String lifecycleReason,
        Instant createdAt,
        Instant updatedAt,
        long version
) {
}
