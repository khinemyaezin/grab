package com.merchant.domain.policy;

import com.grab.framework.id.impl.CommonId;
import com.merchant.domain.aggregate.StorefrontChannelBrand;
import com.merchant.domain.exception.MerchantDomainException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StorefrontChannelBrandPolicyTest {

    private final StorefrontChannelBrandPolicy policy = new StorefrontChannelBrandPolicy();

    @Test
    void requireAttachable_whenMissing_allowsAttach() {
        assertThatCode(() -> policy.requireAttachable(null, new CommonId("channel-1")))
                .doesNotThrowAnyException();
    }

    @Test
    void requireAttachable_whenSameChannel_allowsIdempotentAttach() {
        CommonId storefrontId = new CommonId("sf-1");
        CommonId channelId = new CommonId("channel-1");
        StorefrontChannelBrand existing = new StorefrontChannelBrand(
                new CommonId("sf-1:channel-1"), storefrontId, channelId);

        assertThatCode(() -> policy.requireAttachable(existing, channelId))
                .doesNotThrowAnyException();
    }

    @Test
    void requireAttachable_whenDifferentChannel_rejects() {
        CommonId storefrontId = new CommonId("sf-1");
        CommonId channelId = new CommonId("channel-1");
        StorefrontChannelBrand existing = new StorefrontChannelBrand(
                new CommonId("sf-1:channel-1"), storefrontId, channelId);

        assertThatThrownBy(() -> policy.requireAttachable(existing, new CommonId("channel-2")))
                .isInstanceOf(MerchantDomainException.class);
    }
}
