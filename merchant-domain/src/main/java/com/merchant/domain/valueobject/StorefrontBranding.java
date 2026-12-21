package com.merchant.domain.valueobject;

public record StorefrontBranding(
        StorefrontBio bio,
        StorefrontMediaAsset logo,
        StorefrontMediaAsset banner
) {
    public static StorefrontBranding empty() {
        return new StorefrontBranding(null, null, null);
    }

    public String bioValue() {
        return bio == null ? null : bio.value();
    }

    public String logoStorageKeyValue() {
        return logo == null ? null : logo.storageKey().value();
    }

    public String logoUrlValue() {
        return logo == null ? null : logo.publicUrl();
    }

    public String bannerStorageKeyValue() {
        return banner == null ? null : banner.storageKey().value();
    }

    public String bannerUrlValue() {
        return banner == null ? null : banner.publicUrl();
    }
}
