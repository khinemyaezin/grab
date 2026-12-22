package com.saleschannel.domain.policy;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SalesChannelWebsitePolicyTest {

    private final SalesChannelWebsitePolicy policy = new SalesChannelWebsitePolicy();

    @Test
    void isMerchantWebsite_websiteWithMerchantId_returnsTrue() {
        assertThat(policy.isMerchantWebsite("WEBSITE", "mer-1")).isTrue();
        assertThat(policy.isMerchantWebsite(" website ", "mer-1")).isTrue();
    }

    @Test
    void isMerchantWebsite_nonWebsiteOrMissingMerchant_returnsFalse() {
        assertThat(policy.isMerchantWebsite("MARKETPLACE", "mer-1")).isFalse();
        assertThat(policy.isMerchantWebsite("WEBSITE", null)).isFalse();
        assertThat(policy.isMerchantWebsite("WEBSITE", " ")).isFalse();
        assertThat(policy.isMerchantWebsite(null, "mer-1")).isFalse();
    }
}
