package com.merchant.domain.enums;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MerchantTypeAndStorefrontStatusTest {

    @Test
    void requiresHomeDispatch_c2cSeller_returnsTrueOnlyForC2c() {
        assertThat(MerchantType.C2C_SELLER.requiresHomeDispatch()).isTrue();
        assertThat(MerchantType.THIRD_PARTY.requiresHomeDispatch()).isFalse();
        assertThat(MerchantType.FIRST_PARTY_RETAILER.requiresHomeDispatch()).isFalse();
    }

    @Test
    void fromCode_validAndInvalidInputs_parsesCaseInsensitively() {
        assertThat(MerchantType.fromCode("c2c_seller")).contains(MerchantType.C2C_SELLER);
        assertThat(MerchantType.fromCode("unknown")).isEmpty();
        assertThat(MerchantType.fromCode(null)).isEmpty();
    }

    @Test
    void storefrontStatusHelpers_statusVariants_classifyActiveAndDeactivated() {
        assertThat(StorefrontStatus.ACTIVE.isActive()).isTrue();
        assertThat(StorefrontStatus.DRAFT.isActive()).isFalse();
        assertThat(StorefrontStatus.SUSPENDED.isDeactivated()).isTrue();
        assertThat(StorefrontStatus.CLOSED.isDeactivated()).isTrue();
        assertThat(StorefrontStatus.ACTIVE.isDeactivated()).isFalse();
        assertThat(StorefrontStatus.fromCode("suspended")).contains(StorefrontStatus.SUSPENDED);
    }
}
