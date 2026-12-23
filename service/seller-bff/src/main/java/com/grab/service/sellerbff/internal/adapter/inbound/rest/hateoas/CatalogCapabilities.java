package com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas;

public record CatalogCapabilities(
        boolean canReadCatalog,
        boolean canWriteCatalog,
        boolean quickListingMode,
        boolean canManageVariantMatrix,
        boolean canListRestrictedCategories
) {
    public static CatalogCapabilities none() {
        return new CatalogCapabilities(false, false, false, false, false);
    }

    public boolean canWriteVariantMatrix() {
        return canWriteCatalog && canManageVariantMatrix;
    }

    public String categoryListingRestrictionFilter() {
        return canListRestrictedCategories ? null : "OPEN";
    }
}
