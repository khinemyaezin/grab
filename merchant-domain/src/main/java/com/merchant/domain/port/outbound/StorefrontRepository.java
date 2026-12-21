package com.merchant.domain.port.outbound;

import com.grab.framework.id.Id;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.valueobject.StorefrontSlug;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface StorefrontRepository {
    Optional<Storefront> findById(Id id);

    List<Storefront> findByMerchantId(Id merchantId);

    Optional<Storefront> findDefaultByMerchantId(Id merchantId);

    boolean existsSlug(StorefrontSlug slug, Id excludingId);

    boolean existsActiveSlugCooldownForOtherStorefront(StorefrontSlug slug, Id excludingStorefrontId, Instant now);

    Storefront save(Storefront storefront);
}
