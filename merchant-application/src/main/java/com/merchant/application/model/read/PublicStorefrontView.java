package com.merchant.application.model.read;

import com.merchant.domain.enums.MerchantStatus;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.enums.StorefrontStatus;

public record PublicStorefrontView(
        String storefrontId,
        String merchantId,
        MerchantStatus merchantStatus,
        MerchantType merchantType,
        String salesChannelId,
        String canonicalSlug,
        String name,
        String bio,
        String logoUrl,
        String bannerUrl,
        StorefrontStatus status,
        boolean redirectedFromCooldown
) {
}
