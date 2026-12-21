package com.grab.service.contract.http.account.merchant;

import java.time.Instant;

public record StorefrontHttpResponse(
        String storefrontId,
        String merchantId,
        String salesChannelId,
        String name,
        String slug,
        String status,
        String lifecycleReason,
        Instant createdAt,
        Instant updatedAt,
        long version
) {}
