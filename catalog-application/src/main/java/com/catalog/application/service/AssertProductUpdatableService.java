package com.catalog.application.service;

import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;
import com.catalog.application.model.read.AssertProductUpdatableQuery;
import com.catalog.application.model.read.AssertProductUpdatableResult;
import com.catalog.application.model.read.CategoryView;
import com.catalog.application.model.read.ProductDetailView;
import com.catalog.application.port.inbound.AssertProductUpdatableUseCase;
import com.catalog.application.port.outbound.CategoryQueryPort;
import com.catalog.application.port.outbound.ProductQueryPort;
import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;
import com.catalog.domain.valueobject.ProductStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class AssertProductUpdatableService implements AssertProductUpdatableUseCase {

    private static final String STATUS_ACTIVE = "ACTIVE";

    private final ProductQueryPort productQueryPort;
    private final CategoryQueryPort categoryQueryPort;

    public AssertProductUpdatableService(
            ProductQueryPort productQueryPort,
            CategoryQueryPort categoryQueryPort
    ) {
        this.productQueryPort = Objects.requireNonNull(productQueryPort, "productQueryPort");
        this.categoryQueryPort = Objects.requireNonNull(categoryQueryPort, "categoryQueryPort");
    }

    @Override
    public AssertProductUpdatableResult execute(AssertProductUpdatableQuery query) {
        String productId = query.productId();
        String merchantId = query.merchantId();
        ProductDetailView product = productQueryPort.findDetailByIdAndMerchantId(productId, merchantId)
                .orElseThrow(() -> new CatalogServiceException(
                        new CatalogServiceError.ProductNotFound(productId)
                ));

        if (query.expectedProductVersion() != null && query.expectedProductVersion() != product.version()) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.ConcurrentModification("Product", productId),
                    "Product was modified concurrently."
            );
        }

        validateCategory(query.categoryId());
        ProductStatus currentStatus = product.status();
        validateTargetStatus(currentStatus, query.targetStatus());

        List<AssertProductUpdatableResult.VariantTrackingInfo> variants = collectActiveVariants(product.variants());
        String currentStatusName = currentStatus == null ? null : currentStatus.name();
        return new AssertProductUpdatableResult(productId, currentStatusName, variants);
    }

    private void validateCategory(String categoryId) {
        if (categoryId == null || categoryId.isBlank()) {
            return;
        }
        List<CategoryView> categories = categoryQueryPort.findViewByIds(List.of(categoryId));
        if (categories == null || categories.isEmpty()) {
            throw new CatalogServiceException(new CatalogServiceError.CategoryNotFound(categoryId));
        }
        CategoryView category = categories.getFirst();
        if (!category.active() || !category.listingAllowed()) {
            throw new CatalogServiceException(new CatalogServiceError.CategoryListingProhibited(categoryId));
        }
        if (!category.leaf()) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.CategoryNotLeaf(categoryId),
                    "Category must be a leaf category."
            );
        }
    }

    private void validateTargetStatus(ProductStatus currentStatus, String targetStatusRaw) {
        if (targetStatusRaw == null || targetStatusRaw.isBlank()) {
            return;
        }
        String normalizedTarget = targetStatusRaw.trim().toUpperCase(Locale.ROOT);
        ProductStatus targetStatus;
        try {
            targetStatus = ProductStatus.valueOf(normalizedTarget);
        } catch (IllegalArgumentException exception) {
            throw new CatalogServiceException(
                    new CatalogServiceError.InvalidEnumValue("ProductStatus", targetStatusRaw)
            );
        }
        if (currentStatus != null && !currentStatus.canTransitionTo(targetStatus)) {
            throw new CatalogServiceException(
                    new CatalogDomainError.InvalidProductStatusTransition(currentStatus.name(), targetStatus.name())
            );
        }
    }

    private List<AssertProductUpdatableResult.VariantTrackingInfo> collectActiveVariants(
            List<ProductDetailView.VariantView> rawVariants
    ) {
        if (rawVariants == null || rawVariants.isEmpty()) {
            return List.of();
        }
        List<AssertProductUpdatableResult.VariantTrackingInfo> tracking = new ArrayList<>();
        for (ProductDetailView.VariantView variant : rawVariants) {
            if (STATUS_ACTIVE.equalsIgnoreCase(variant.status())) {
                AssertProductUpdatableResult.VariantTrackingInfo info =
                        new AssertProductUpdatableResult.VariantTrackingInfo(
                                variant.id(),
                                variant.sku(),
                                variant.manageInventory()
                        );
                tracking.add(info);
            }
        }
        return List.copyOf(tracking);
    }
}
