package com.merchant.application.model.write;

import com.merchant.application.model.read.StorefrontView;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.valueobject.StorefrontBranding;

import java.time.Instant;

public record StorefrontResult(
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
) {
    public static StorefrontResult from(Storefront storefront, String salesChannelId) {
        StorefrontBranding branding = storefront.getBranding();
        return new StorefrontResult(
                storefront.getId().getValue(),
                storefront.getMerchantId().getValue(),
                salesChannelId,
                storefront.getName().value(),
                storefront.getSlug().value(),
                branding.bioValue(),
                branding.logoStorageKeyValue(),
                branding.logoUrlValue(),
                branding.bannerStorageKeyValue(),
                branding.bannerUrlValue(),
                storefront.getStatus().name(),
                storefront.isDefaultStorefront(),
                storefront.getLifecycleReason() == null ? null : storefront.getLifecycleReason().value(),
                storefront.getCreatedAt(),
                storefront.getUpdatedAt(),
                storefront.getVersion()
        );
    }

    public static StorefrontResult from(StorefrontView view) {
        return new StorefrontResult(
                view.id(),
                view.merchantId(),
                view.salesChannelId(),
                view.name(),
                view.slug(),
                view.bio(),
                view.logoStorageKey(),
                view.logoUrl(),
                view.bannerStorageKey(),
                view.bannerUrl(),
                view.status() == null ? null : view.status().name(),
                view.defaultStorefront(),
                view.lifecycleReason(),
                view.createdAt(),
                view.updatedAt(),
                view.version()
        );
    }
}
