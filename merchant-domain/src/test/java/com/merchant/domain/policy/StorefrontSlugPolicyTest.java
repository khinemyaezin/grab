package com.merchant.domain.policy;

import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.valueobject.StorefrontSlug;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StorefrontSlugPolicyTest {
    private final StorefrontSlugPolicy policy = new StorefrontSlugPolicy();

    @Test
    void requireNotReserved_shouldRejectReservedSlugs() {
        assertThat(policy.isReserved("admin")).isTrue();
        assertThat(policy.isReserved("marketplace")).isTrue();
        assertThatThrownBy(() -> policy.requireNotReserved(new StorefrontSlug("admin")))
                .isInstanceOf(MerchantDomainException.class)
                .extracting(ex -> ((MerchantDomainException) ex).getMessageSource())
                .isInstanceOf(MerchantDomainError.ReservedSlug.class);
    }

    @Test
    void requireNotReserved_shouldAllowRegularSlugs() {
        assertThatCode(() -> policy.requireNotReserved(new StorefrontSlug("urban-wear")))
                .doesNotThrowAnyException();
    }

    @Test
    void requireAvailable_shouldRejectDuplicateAndCooldownConflicts() {
        StorefrontSlug slug = new StorefrontSlug("urban-wear");

        assertThatThrownBy(() -> policy.requireAvailable(slug, true, false))
                .isInstanceOf(MerchantDomainException.class)
                .extracting(ex -> ((MerchantDomainException) ex).getMessageSource())
                .isInstanceOf(MerchantDomainError.DuplicateSlug.class);

        assertThatThrownBy(() -> policy.requireAvailable(slug, false, true))
                .isInstanceOf(MerchantDomainException.class)
                .extracting(ex -> ((MerchantDomainException) ex).getMessageSource())
                .isInstanceOf(MerchantDomainError.SlugInCooldown.class);

        assertThatCode(() -> policy.requireAvailable(slug, false, false))
                .doesNotThrowAnyException();
    }
}
