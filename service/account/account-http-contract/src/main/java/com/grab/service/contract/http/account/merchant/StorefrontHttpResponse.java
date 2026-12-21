package com.grab.service.contract.http.account.merchant;

import java.time.Instant;

public record StorefrontHttpResponse(
        String storefrontId,
        String merchantId,
        String salesChannelId,
        String name,
        String slug,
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
