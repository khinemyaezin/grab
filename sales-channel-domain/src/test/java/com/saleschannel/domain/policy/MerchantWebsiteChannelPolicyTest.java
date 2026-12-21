package com.saleschannel.domain.policy;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MerchantWebsiteChannelPolicyTest {
    private final MerchantWebsiteChannelPolicy policy = new MerchantWebsiteChannelPolicy();

    @Test
    void supportsAutomaticProvisioning_allowsThirdPartyAndC2cOnly() {
        assertThat(policy.supportsAutomaticProvisioning("THIRD_PARTY")).isTrue();
        assertThat(policy.supportsAutomaticProvisioning("c2c_seller")).isTrue();
        assertThat(policy.supportsAutomaticProvisioning("FIRST_PARTY_RETAILER")).isFalse();
        assertThat(policy.supportsAutomaticProvisioning("B2B_ENTERPRISE")).isFalse();
    }

    @Test
    void supportsAutomaticProvisioning_allowsNullOrBlankForLegacyRecovery() {
        assertThat(policy.supportsAutomaticProvisioning(null)).isTrue();
        assertThat(policy.supportsAutomaticProvisioning("   ")).isTrue();
    }
}
