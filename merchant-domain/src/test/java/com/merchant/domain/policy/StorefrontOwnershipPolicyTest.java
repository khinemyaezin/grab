package com.merchant.domain.policy;

import com.grab.framework.id.impl.CommonId;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.valueobject.StorefrontName;
import com.merchant.domain.valueobject.StorefrontSlug;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StorefrontOwnershipPolicyTest {
    private final StorefrontOwnershipPolicy policy = new StorefrontOwnershipPolicy();

    @Test
    void requireOwned_shouldAllowOwnerAndRejectForeignMerchantWithNotFoundError() {
        Storefront storefront = Storefront.createDraft(
                new CommonId("sf-1"),
                new CommonId("mer-1"),
                new StorefrontName("Shop"),
                new StorefrontSlug("shop"),
                Instant.parse("2026-09-17T00:00:00Z")
        );

        assertThatCode(() -> policy.requireOwned(storefront, new CommonId("mer-1")))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> policy.requireOwned(storefront, new CommonId("mer-2")))
                .isInstanceOf(MerchantDomainException.class)
                .extracting(ex -> ((MerchantDomainException) ex).getMessageSource())
                .isInstanceOf(MerchantDomainError.StorefrontNotOwned.class);
    }
}
