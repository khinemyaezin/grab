package com.merchant.domain.policy;

import com.grab.framework.id.impl.CommonId;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.valueobject.StorefrontMediaKey;
import com.merchant.domain.valueobject.StorefrontMediaType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StorefrontMediaPolicyTest {
    private final StorefrontMediaPolicy policy = new StorefrontMediaPolicy();

    @Test
    void requireValidUpload_shouldAcceptAllowedImagesWithinSizeLimit() {
        assertThatCode(() -> policy.requireValidUpload(StorefrontMediaType.LOGO, "logo.png", "image/png", 1024L))
                .doesNotThrowAnyException();
        assertThatCode(() -> policy.requireValidUpload(StorefrontMediaType.BANNER, "banner.webp", "image/webp", 4L * 1024L * 1024L))
                .doesNotThrowAnyException();
    }

    @Test
    void requireValidUpload_shouldRejectDisallowedMimeTypesAndOversizedFiles() {
        assertThatThrownBy(() -> policy.requireValidUpload(StorefrontMediaType.LOGO, "logo.svg", "image/svg+xml", 1024L))
                .isInstanceOf(MerchantDomainException.class);
        assertThatThrownBy(() -> policy.requireValidUpload(StorefrontMediaType.LOGO, "logo.jpg", "image/jpeg", 3L * 1024L * 1024L))
                .isInstanceOf(MerchantDomainException.class);
        assertThatThrownBy(() -> policy.requireValidUpload(StorefrontMediaType.BANNER, "banner.png", "image/png", 0L))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void requireOwnedMediaKey_shouldRejectCrossTenantAndWrongMediaSlot() {
        CommonId merchantId = new CommonId("merchant-1");
        CommonId storefrontId = new CommonId("storefront-1");
        StorefrontMediaKey validLogo = StorefrontMediaKey.forAsset(
                merchantId,
                storefrontId,
                StorefrontMediaType.LOGO,
                new CommonId("asset-1"),
                ".png"
        );

        assertThatCode(() -> policy.requireOwnedMediaKey(validLogo, merchantId, storefrontId, StorefrontMediaType.LOGO))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> policy.requireOwnedMediaKey(validLogo, new CommonId("merchant-2"), storefrontId, StorefrontMediaType.LOGO))
                .isInstanceOf(MerchantDomainException.class);
        assertThatThrownBy(() -> policy.requireOwnedMediaKey(validLogo, merchantId, storefrontId, StorefrontMediaType.BANNER))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void sanitizedExtension_shouldFallbackToMimeType() {
        assertThat(policy.sanitizedExtension("photo.JPG", "image/jpeg")).isEqualTo(".jpg");
        assertThat(policy.sanitizedExtension("photo.exe", "image/webp")).isEqualTo(".webp");
        assertThat(policy.sanitizedExtension("photo", "image/png")).isEqualTo(".png");
    }
}
