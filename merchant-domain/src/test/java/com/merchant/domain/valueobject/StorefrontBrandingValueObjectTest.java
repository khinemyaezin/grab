package com.merchant.domain.valueobject;

import com.grab.framework.id.impl.CommonId;
import com.merchant.domain.exception.MerchantDomainException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StorefrontBrandingValueObjectTest {

    @Test
    void storefrontBio_shouldNormalizeBlankAndEnforceMaxLength() {
        assertThat(StorefrontBio.ofNullable(null)).isNull();
        assertThat(StorefrontBio.ofNullable("   ")).isNull();
        assertThat(new StorefrontBio("  Hello world  ").value()).isEqualTo("Hello world");

        String tooLong = "a".repeat(StorefrontBio.MAX_LENGTH + 1);
        assertThatThrownBy(() -> new StorefrontBio(tooLong))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void storefrontMediaKey_shouldRejectPathTraversalAndBlank() {
        assertThatThrownBy(() -> new StorefrontMediaKey("  "))
                .isInstanceOf(MerchantDomainException.class);
        assertThatThrownBy(() -> new StorefrontMediaKey("merchants/m1/../secret.png"))
                .isInstanceOf(MerchantDomainException.class);

        StorefrontMediaKey key = StorefrontMediaKey.forAsset(
                new CommonId("m1"),
                new CommonId("sf1"),
                StorefrontMediaType.BANNER,
                new CommonId("obj1"),
                ".webp"
        );
        assertThat(key.value()).isEqualTo("merchants/m1/storefronts/sf1/banner/obj1.webp");
        assertThat(key.isOwnedBy(new CommonId("m1"), new CommonId("sf1"), StorefrontMediaType.BANNER)).isTrue();
    }
}
