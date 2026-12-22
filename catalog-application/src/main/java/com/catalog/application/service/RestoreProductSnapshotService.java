package com.catalog.application.service;

import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;
import com.catalog.application.model.write.ProductBeforeSnapshot;
import com.catalog.application.model.write.RestoreProductSnapshotCommand;
import com.catalog.application.port.inbound.RestoreProductSnapshotUseCase;
import com.catalog.domain.aggregate.Description;
import com.catalog.domain.aggregate.Product;
import com.catalog.domain.aggregate.ProductMedia;
import com.catalog.domain.aggregate.ProductVariant;
import com.catalog.domain.port.outbound.ProductRepository;
import com.catalog.domain.valueobject.ListingCondition;
import com.catalog.domain.valueobject.ProductMetadata;
import com.catalog.domain.valueobject.ProductStatus;
import com.catalog.domain.valueobject.ProductVariantStatus;
import com.catalog.domain.valueobject.ProductVariation;
import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class RestoreProductSnapshotService implements RestoreProductSnapshotUseCase {

    private static final Logger log = Loggers.getLogger(RestoreProductSnapshotService.class);

    private final ProductRepository productRepository;

    public RestoreProductSnapshotService(ProductRepository productRepository) {
        this.productRepository = Objects.requireNonNull(productRepository, "productRepository");
    }

    @Override
    public void execute(RestoreProductSnapshotCommand command) {
        Id productId = command.productId();
        Id merchantId = command.merchantId();
        Product product = productRepository.find(productId, merchantId)
                .orElseThrow(() -> new CatalogServiceException(
                        new CatalogServiceError.ProductNotFound(productId.getValue())
                ));

        ProductBeforeSnapshot snapshot = command.snapshot();
        if (snapshot == null) {
            return;
        }

        ProductMetadata previousMetadata = toMetadata(snapshot);
        ProductStatus previousStatus = parseProductStatus(snapshot.status());
        List<Description> previousDescriptions = toDescriptions(snapshot.descriptions());
        List<ProductMedia> previousMedias = toMedias(snapshot.medias());
        List<ProductVariant> previousVariants = toVariants(snapshot.variants());

        boolean alreadyRestored = isAlreadyRestored(
                product,
                previousMetadata,
                previousStatus,
                previousDescriptions,
                previousMedias,
                previousVariants
        );
        if (alreadyRestored) {
            return;
        }

        verifyCasGuard(product, command);

        log.info("Restoring product snapshot productId={} status={}", productId.getValue(), previousStatus.name());
        product.restoreSnapshot(
                previousMetadata,
                previousStatus,
                previousDescriptions,
                previousMedias,
                previousVariants
        );
        productRepository.save(product);
    }

    private void verifyCasGuard(Product product, RestoreProductSnapshotCommand command) {
        String expectedName = command.expectedCurrentName();
        Id expectedCategoryId = command.expectedCurrentCategoryId();
        String expectedSlug = command.expectedCurrentSlug();

        boolean nameConflict = expectedName != null && !Objects.equals(expectedName, product.getName());
        boolean categoryConflict = expectedCategoryId != null
                && !Objects.equals(expectedCategoryId, product.getCategoryId());
        boolean slugConflict = expectedSlug != null && !Objects.equals(expectedSlug, product.getSlug());

        if (nameConflict || categoryConflict || slugConflict) {
            Id productId = product.getId();
            throw new CatalogServiceException(
                    new CatalogServiceError.ProductUpdateConflict(productId.getValue()),
                    "Product modified concurrently before snapshot compensation"
            );
        }
    }

    private boolean isAlreadyRestored(
            Product product,
            ProductMetadata previousMetadata,
            ProductStatus previousStatus,
            List<Description> previousDescriptions,
            List<ProductMedia> previousMedias,
            List<ProductVariant> previousVariants
    ) {
        if (!Objects.equals(product.metadata(), previousMetadata)) {
            return false;
        }
        if (!Objects.equals(product.getStatus(), previousStatus)) {
            return false;
        }
        if (!Objects.equals(product.getDescriptions(), previousDescriptions)) {
            return false;
        }
        if (!Objects.equals(product.getMedias(), previousMedias)) {
            return false;
        }
        return variantsMatch(product.getVariants(), previousVariants);
    }

    private boolean variantsMatch(List<ProductVariant> current, List<ProductVariant> target) {
        if (current.size() != target.size()) {
            return false;
        }
        for (int index = 0; index < current.size(); index++) {
            ProductVariant left = current.get(index);
            ProductVariant right = target.get(index);
            if (!Objects.equals(left.getId(), right.getId())) {
                return false;
            }
            if (!Objects.equals(left.getSku(), right.getSku())) {
                return false;
            }
            if (!Objects.equals(left.getBarcode(), right.getBarcode())) {
                return false;
            }
            if (!Objects.equals(left.getStatus(), right.getStatus())) {
                return false;
            }
            if (left.isManageInventory() != right.isManageInventory()) {
                return false;
            }
            if (!Objects.equals(left.getVariations(), right.getVariations())) {
                return false;
            }
            if (!Objects.equals(left.getMediaIds(), right.getMediaIds())) {
                return false;
            }
            if (!Objects.equals(left.getThumbnailMediaId(), right.getThumbnailMediaId())) {
                return false;
            }
        }
        return true;
    }

    private ProductMetadata toMetadata(ProductBeforeSnapshot snapshot) {
        Id categoryId = new CommonId(snapshot.categoryId());
        ListingCondition condition = snapshot.condition() == null || snapshot.condition().isBlank()
                ? null
                : ListingCondition.valueOf(snapshot.condition());
        return new ProductMetadata(
                snapshot.name(),
                categoryId,
                condition,
                snapshot.conditionNote(),
                snapshot.slug()
        );
    }

    private ProductStatus parseProductStatus(String status) {
        if (status == null || status.isBlank()) {
            return ProductStatus.DRAFT;
        }
        return ProductStatus.valueOf(status);
    }

    private List<Description> toDescriptions(List<ProductBeforeSnapshot.DescriptionSnapshot> snapshots) {
        List<Description> descriptions = new ArrayList<>();
        if (snapshots != null) {
            for (ProductBeforeSnapshot.DescriptionSnapshot item : snapshots) {
                Id id = item.id() == null ? null : new CommonId(item.id());
                descriptions.add(new Description(id, item.name(), item.title(), item.description()));
            }
        }
        return List.copyOf(descriptions);
    }

    private List<ProductMedia> toMedias(List<ProductBeforeSnapshot.MediaSnapshot> snapshots) {
        List<ProductMedia> medias = new ArrayList<>();
        if (snapshots != null) {
            for (ProductBeforeSnapshot.MediaSnapshot item : snapshots) {
                Id id = item.id() == null ? null : new CommonId(item.id());
                medias.add(new ProductMedia(id, item.storageKey(), item.url(), item.contentType(), item.rank()));
            }
        }
        return List.copyOf(medias);
    }

    private List<ProductVariant> toVariants(List<ProductBeforeSnapshot.VariantSnapshot> snapshots) {
        List<ProductVariant> variants = new ArrayList<>();
        if (snapshots != null) {
            for (ProductBeforeSnapshot.VariantSnapshot item : snapshots) {
                Id variantId = new CommonId(item.variantId());
                ProductVariantStatus status = item.status() == null || item.status().isBlank()
                        ? ProductVariantStatus.ACTIVE
                        : ProductVariantStatus.valueOf(item.status());
                List<ProductVariation> variations = toVariations(item.variations());
                Set<Id> mediaIds = toMediaIds(item.mediaIds());
                Id thumbnailId = item.thumbnailMediaId() == null ? null : new CommonId(item.thumbnailMediaId());
                ProductVariant variant = new ProductVariant(
                        variantId,
                        item.sku(),
                        item.barcode(),
                        status,
                        variations,
                        item.manageInventory(),
                        mediaIds,
                        thumbnailId,
                        0L
                );
                variants.add(variant);
            }
        }
        return List.copyOf(variants);
    }

    private List<ProductVariation> toVariations(List<ProductBeforeSnapshot.VariationSnapshot> snapshots) {
        List<ProductVariation> variations = new ArrayList<>();
        if (snapshots != null) {
            for (ProductBeforeSnapshot.VariationSnapshot item : snapshots) {
                Id optionId = new CommonId(item.optionId());
                Id typeId = new CommonId(item.typeId());
                variations.add(new ProductVariation(optionId, typeId));
            }
        }
        return List.copyOf(variations);
    }

    private Set<Id> toMediaIds(List<String> rawIds) {
        Set<Id> ids = new LinkedHashSet<>();
        if (rawIds != null) {
            for (String rawId : rawIds) {
                ids.add(new CommonId(rawId));
            }
        }
        return ids;
    }
}
