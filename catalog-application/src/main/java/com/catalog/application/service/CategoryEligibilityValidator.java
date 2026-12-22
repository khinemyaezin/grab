package com.catalog.application.service;

import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;
import com.catalog.application.model.read.CategoryView;
import com.catalog.application.port.outbound.SellerListingCapabilityPort;
import com.catalog.domain.aggregate.Category;
import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;
import com.catalog.domain.policy.CategoryEligibilityPolicy;
import com.catalog.domain.valueobject.ListingCapability;
import com.catalog.domain.valueobject.ListingRestriction;
import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;

import java.util.Objects;
import java.util.Set;

public class CategoryEligibilityValidator {

    private final SellerListingCapabilityPort capabilityPort;

    public CategoryEligibilityValidator(SellerListingCapabilityPort capabilityPort) {
        this.capabilityPort = Objects.requireNonNull(capabilityPort, "capabilityPort");
    }

    public void validate(Category category, Id merchantId) {
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(merchantId, "merchantId");
        Set<ListingCapability> capabilities = resolveCapabilities(merchantId);
        CategoryEligibilityPolicy.validate(category, capabilities);
    }

    public void validateView(CategoryView category, String merchantId) {
        Objects.requireNonNull(category, "category");
        String categoryId = category.id();
        if (!category.active() || !category.listingAllowed()) {
            throw new CatalogServiceException(new CatalogServiceError.CategoryListingProhibited(categoryId));
        }
        if (!category.leaf()) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.CategoryNotLeaf(categoryId),
                    "Category must be a leaf category."
            );
        }
        if (category.listingRestriction() == ListingRestriction.RESTRICTED) {
            Id resolvedMerchantId = (merchantId == null || merchantId.isBlank()) ? null : new CommonId(merchantId);
            Set<ListingCapability> capabilities = resolvedMerchantId == null
                    ? Set.of()
                    : resolveCapabilities(resolvedMerchantId);
            if (!capabilities.contains(ListingCapability.RESTRICTED_CATEGORY_LISTING)) {
                throw new CatalogServiceException(new CatalogServiceError.CategoryListingRestricted(categoryId));
            }
        }
    }

    private Set<ListingCapability> resolveCapabilities(Id merchantId) {
        Set<ListingCapability> resolved = capabilityPort.findCapabilities(merchantId);
        return resolved == null ? Set.of() : resolved;
    }
}
