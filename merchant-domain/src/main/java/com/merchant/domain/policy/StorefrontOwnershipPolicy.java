package com.merchant.domain.policy;

import com.grab.framework.id.Id;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;

import java.util.Objects;

public final class StorefrontOwnershipPolicy {

    public void requireOwned(Storefront storefront, Id merchantId) {
        Objects.requireNonNull(storefront, "storefront is required");
        Objects.requireNonNull(merchantId, "merchantId is required");
        if (!storefront.getMerchantId().equals(merchantId)) {
            throw new MerchantDomainException(
                    new MerchantDomainError.StorefrontNotOwned(storefront.getId().getValue(), merchantId.getValue()),
                    "Storefront not found for merchant"
            );
        }
    }
}
