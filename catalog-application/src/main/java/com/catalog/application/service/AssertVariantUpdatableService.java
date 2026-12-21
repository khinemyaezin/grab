package com.catalog.application.service;

import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;
import com.catalog.application.model.read.AssertVariantUpdatableQuery;
import com.catalog.application.model.read.AssertVariantUpdatableResult;
import com.catalog.application.model.read.ProductDetailView;
import com.catalog.application.model.read.ProductPublicationView;
import com.catalog.application.port.inbound.AssertVariantUpdatableUseCase;
import com.catalog.application.port.outbound.ProductQueryPort;
import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;
import com.catalog.domain.valueobject.Sku;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class AssertVariantUpdatableService implements AssertVariantUpdatableUseCase {

    private static final String STATUS_ACTIVE = "ACTIVE";

    private final ProductQueryPort productQueryPort;

    public AssertVariantUpdatableService(ProductQueryPort productQueryPort) {
        this.productQueryPort = Objects.requireNonNull(productQueryPort, "productQueryPort");
    }

    @Override
    public AssertVariantUpdatableResult execute(AssertVariantUpdatableQuery query) {
        String productId = query.productId();
        String merchantId = query.merchantId();
        String variantId = query.variantId();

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

        ProductDetailView.VariantView variant = findVariant(product.variants(), variantId);
        if (variant == null) {
            throw new CatalogServiceException(new CatalogServiceError.VariantNotFound(variantId));
        }

        if (query.expectedVariantVersion() != null && query.expectedVariantVersion() != variant.version()) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.ConcurrentModification("ProductVariant", variantId),
                    "Product variant was modified concurrently."
            );
        }

        if (!STATUS_ACTIVE.equalsIgnoreCase(variant.status())) {
            throw new CatalogServiceException(new CatalogServiceError.VariantDeletedCannotUpdate(variantId));
        }

        String currentSku = variant.sku();
        String targetSku = query.targetSku();
        if (targetSku != null && !targetSku.isBlank()) {
            Sku normalizedTargetSku = Sku.of(targetSku);
            Sku normalizedCurrentSku = Sku.of(currentSku);
            if (!normalizedCurrentSku.sameAs(normalizedTargetSku)) {
                boolean skuTaken = productQueryPort.isSkuTaken(merchantId, normalizedTargetSku.value(), variantId);
                if (skuTaken) {
                    throw new CatalogServiceException(new CatalogServiceError.SkuAlreadyExists(normalizedTargetSku.value()));
                }
            }
        }

        List<String> publishedChannels = resolvePublishedChannels(productId, variantId);
        boolean currentManageInventory = variant.manageInventory();
        return new AssertVariantUpdatableResult(
                productId,
                variantId,
                currentSku,
                currentManageInventory,
                publishedChannels
        );
    }

    private ProductDetailView.VariantView findVariant(
            List<ProductDetailView.VariantView> variants,
            String variantId
    ) {
        if (variants == null) {
            return null;
        }
        for (ProductDetailView.VariantView variant : variants) {
            if (variantId.equals(variant.id())) {
                return variant;
            }
        }
        return null;
    }

    private List<String> resolvePublishedChannels(String productId, String variantId) {
        List<ProductPublicationView> publications = productQueryPort.findPublicationsByProductIds(List.of(productId));
        Set<String> channelIds = new LinkedHashSet<>();
        if (publications != null) {
            for (ProductPublicationView publication : publications) {
                if (variantId.equals(publication.variantId())) {
                    channelIds.add(publication.salesChannelId());
                }
            }
        }
        return List.copyOf(channelIds);
    }
}
