package com.merchant.application.model.write;

import com.merchant.application.model.read.StorefrontView;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.enums.StorefrontStatus;
import com.merchant.domain.valueobject.LifecycleReason;

import java.time.Instant;

public record StorefrontResult(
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
) {
    public static StorefrontResult from(Storefront storefront) {
        return from(storefront, null);
    }

    public static StorefrontResult from(Storefront storefront, String salesChannelId) {
        LifecycleReason reason = storefront.getLifecycleReason();
        String reasonValue = reason == null ? null : reason.value();
        StorefrontStatus status = storefront.getStatus();
        return new StorefrontResult(
                storefront.getId().getValue(),
                storefront.getMerchantId().getValue(),
                salesChannelId,
                storefront.getName().value(),
                storefront.getSlug().value(),
                status.name(),
                reasonValue,
                storefront.getCreatedAt(),
                storefront.getUpdatedAt(),
                storefront.getVersion()
        );
    }

    public static StorefrontResult from(StorefrontView view) {
        StorefrontStatus status = view.status();
        String statusName = status == null ? null : status.name();
        return new StorefrontResult(
                view.id(),
                view.merchantId(),
                view.salesChannelId(),
                view.name(),
                view.slug(),
                statusName,
                view.lifecycleReason(),
                view.createdAt(),
                view.updatedAt(),
                view.version()
        );
    }
}
