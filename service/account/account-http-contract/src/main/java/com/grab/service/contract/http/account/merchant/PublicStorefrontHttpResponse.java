package com.grab.service.contract.http.account.merchant;

public record PublicStorefrontHttpResponse(
        String storefrontId,
        String merchantId,
        String merchantStatus,
        String sellerType,
        String salesChannelId,
        String canonicalSlug,
        String name,
        String bio,
        String logoUrl,
        String bannerUrl,
        String status,
        boolean redirectedFromCooldown
) {}
