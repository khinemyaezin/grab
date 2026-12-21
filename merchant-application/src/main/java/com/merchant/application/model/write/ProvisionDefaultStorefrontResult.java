package com.merchant.application.model.write;

import com.grab.framework.id.Id;

public record ProvisionDefaultStorefrontResult(
        Id storefrontId,
        String slug,
        boolean created,
        boolean skipped,
        boolean slugCollision
) {
    public static ProvisionDefaultStorefrontResult asSkipped() {
        return new ProvisionDefaultStorefrontResult(null, null, false, true, false);
    }

    public static ProvisionDefaultStorefrontResult asSlugCollision(String candidateSlug) {
        return new ProvisionDefaultStorefrontResult(null, candidateSlug, false, false, true);
    }

    public static ProvisionDefaultStorefrontResult asExisting(Id storefrontId, String slug) {
        return new ProvisionDefaultStorefrontResult(storefrontId, slug, false, false, false);
    }

    public static ProvisionDefaultStorefrontResult asCreated(Id storefrontId, String slug) {
        return new ProvisionDefaultStorefrontResult(storefrontId, slug, true, false, false);
    }
}
