package com.catalog.domain.aggregate;

import com.catalog.domain.event.CategoryChangedEvent;
import com.catalog.domain.event.ProductDeletedEvent;
import com.catalog.domain.event.ProductRestoredEvent;
import com.catalog.domain.event.ProductStatusChangedEvent;
import com.catalog.domain.event.ProductSuspendedEvent;
import com.catalog.domain.event.ProductMediaChangedEvent;
import com.catalog.domain.event.ProductUpdatedEvent;
import com.catalog.domain.event.ProductVariantAddedEvent;
import com.catalog.domain.event.VariantMediaChangedEvent;
import com.catalog.domain.event.ProductVariantChangeEvent;
import com.catalog.domain.event.ProductVariantDeletedEvent;
import com.catalog.domain.event.ProductVariantRestoredEvent;
import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;
import com.catalog.domain.valueobject.*;
import com.grab.framework.domain.AggregateRoot;
import com.grab.framework.domain.Entity;
import com.grab.framework.id.Id;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * A product has list of variants. Variant order can be neglect.
 * {Product -> [ {SKU1, GREEN, SMALL}, {SKU2, GREEN, LARGE} ]}
 */
public class Product extends AggregateRoot<Id> {
    private final List<ProductVariant> variants = new ArrayList<>();
    private final List<Description> descriptions = new ArrayList<>();
    private final List<ProductMedia> medias = new ArrayList<>();

    @Setter
    @Getter
    private String name;

    @Getter
    private final Id merchantId;

    @Getter
    private Id categoryId;

    @Getter
    private ProductStatus status;

    @Getter
    private String slug;

    @Getter
    @Setter
    private boolean featured;

    @Getter
    private ListingCondition listingCondition;

    private Product(Id id, Id merchantId, String name, Id categoryId) {
        super(id);
        this.merchantId = Objects.requireNonNull(merchantId);
        this.name = Objects.requireNonNull(name);
        this.categoryId = Objects.requireNonNull(categoryId);
        this.status = ProductStatus.DRAFT;
        this.slug = generateSlug(name);
    }

    public Product(
            Id id,
            Id merchantId,
            String name,
            Id categoryId,
            ListingCondition listingCondition,
            ProductStatus status,
            String slug,
            List<Description> descriptions,
            List<ProductMedia> medias,
            List<ProductVariant> variants
    ) {
        super(id);
        this.merchantId = Objects.requireNonNull(merchantId);
        this.name = Objects.requireNonNull(name);
        this.categoryId = Objects.requireNonNull(categoryId);
        this.listingCondition = listingCondition;
        this.status = status == null ? ProductStatus.DRAFT : status;
        this.slug = slug == null ? generateSlug(name) : slug;
        if (descriptions != null) {
            this.descriptions.addAll(descriptions);
        }
        if (medias != null) {
            this.medias.addAll(medias);
        }
        if (variants != null) {
            this.variants.addAll(variants);
        }
    }

    public static Product create(Id id, Id merchantId, String name, Id categoryId) {
        return new Product(id, merchantId, name, categoryId);
    }

    /** @deprecated compatibility for pre-merchant callers; new code must supply the owner. */
    @Deprecated
    public static Product create(Id id, String name, Id categoryId) {
        return create(id, id, name, categoryId);
    }

    public static Product create(
            Id id,
            Id merchantId,
            String name,
            Id categoryId,
            ListingCondition condition,
            String slug,
            List<Description> descriptions,
            List<ProductMedia> medias
    ) {
        Product product = new Product(id, merchantId, name, categoryId);
        product.listingCondition = condition;
        if (slug != null && !slug.isBlank()) {
            product.slug = slug;
        }
        if (descriptions != null) {
            product.descriptions.addAll(descriptions);
        }
        if (medias != null) {
            product.medias.addAll(medias);
        }
        return product;
    }

    /** @deprecated compatibility for pre-merchant callers; new code must supply the owner. */
    @Deprecated
    public static Product create(
            Id id,
            String name,
            Id categoryId,
            ListingCondition condition,
            String slug,
            List<Description> descriptions,
            List<ProductMedia> medias
    ) {
        return create(id, id, name, categoryId, condition, slug, descriptions, medias);
    }


    public void changeCategory(Id categoryId) {
        if (Objects.equals(this.categoryId, categoryId)) {
            return;
        }

        CategoryChangedEvent categoryChangedEvent = new CategoryChangedEvent(this.categoryId, categoryId, super.getId());
        this.categoryId = categoryId;

        super.addEvent(categoryChangedEvent);
    }

    public List<ProductVariant> getVariants() {
        return Collections.unmodifiableList(variants);
    }

    public List<Description> getDescriptions() {
        return Collections.unmodifiableList(descriptions);
    }

    public List<ProductMedia> getMedias() {
        return Collections.unmodifiableList(medias);
    }

    public List<ProductVariant> getActiveVariants() {
        return variants.stream()
                .filter(ProductVariant::isActive)
                .toList();
    }

    public Optional<ProductVariant> findVariantById(Id id) {
        return variants.stream()
                .filter(v -> Objects.equals(v.getId(), id))
                .findFirst();
    }

    public Optional<ProductVariant> findVariantByVariation(Set<ProductVariation> variations) {
        return variants.stream()
                .filter(v -> v.getVariations().equals(variations))
                .findFirst();
    }

    public Optional<ProductVariant> findVariantBySku(String sku) {
        return variants.stream()
                .filter(v -> v.getSku().equalsIgnoreCase(sku))
                .findFirst();
    }

    public boolean restoreVariant(Id id) {
        return findVariantById(id)
                .filter(ProductVariant::isDeleted)
                .map(v -> {
                    v.activate();
                    super.addEvent(new ProductVariantRestoredEvent(this.getId(), v.getId()));
                    return true;
                })
                .orElse(false);
    }

    /**
     * @param variant the variant to be added. Its ID can be null or non-null, but if non-null, it must not conflict with existing variants.
     * @throws CatalogDomainValidationException if the variant has duplicate SKU or duplicate variation combination with existing variants.
     */
    public void addVariant(ProductVariant variant) throws CatalogDomainValidationException{
        addVariant(variant, this.variants.size());
    }

    public void addVariant(ProductVariant variant, int index) throws CatalogDomainValidationException{
        if (hasDuplicateVariant(variant, index))
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.DuplicateSKU(variant.getSku()),
                    "Duplicate variant with SKU: " + variant.getSku()
            );
        this.variants.add(index, variant);
        super.addEvent(new ProductVariantAddedEvent(
                this.getId(),
                variant.getId(),
                variant.getSku(),
                this.name,
                variant.isManageInventory()
        ));
    }

    private boolean hasDuplicateVariant(ProductVariant candidate, int ignoredVariantIndex) {
        for (int i = 0; i < variants.size(); i++) {
            if (ignoredVariantIndex >= 0 && i == ignoredVariantIndex) {
                continue;
            }
            ProductVariant existing = variants.get(i);
            boolean duplicateSku = existing.getSku().equalsIgnoreCase(candidate.getSku());
            boolean duplicateCombination = Objects.equals(existing.getVariations(), candidate.getVariations());
            if (duplicateSku || duplicateCombination) {
                return true;
            }
        }
        return false;
    }

    public boolean updateVariant(ProductVariant existing, ProductVariant newVariant) {
        int index = variants.indexOf(existing);
        if(index == -1)
            return false;

        if (hasDuplicateVariant(newVariant, index))
            return false;

        variants.set(index, newVariant);
        super.addEvent(new ProductVariantChangeEvent(
                this.getId(),
                newVariant.getId(),
                newVariant.getSku(),
                newVariant.isManageInventory()
        ));
        return true;
    }

    public void removeVariant(Id id) {
        ensureLastActiveVariantIsNotRemoved(Set.of(id));

        Optional<ProductVariant> existing = findVariantById(id);
        boolean removed = variants.removeIf(v -> Objects.equals(id, v.getId()));
        if (removed) {
            super.addEvent(new ProductVariantDeletedEvent(this.getId(), this.getCategoryId(), id));
            if (existing.filter(ProductVariant::isActive).isPresent()) {
                archiveIfUnsellable();
            }
        }
    }

    public void applySoftDeleteVariants(Collection<Id> variantIds) {
        if (variantIds == null || variantIds.isEmpty()) return;

        Set<Id> removalIds = new HashSet<>(variantIds.size());
        for (Id id : variantIds) {
            if (id != null) removalIds.add(id);
        }

        ensureLastActiveVariantIsNotRemoved(removalIds);

        for (ProductVariant variant : this.variants) {
            if (variant.isActive() && removalIds.contains(variant.getId())) {
                variant.markAsDeleted();
                super.addEvent(new ProductVariantDeletedEvent(this.getId(), this.getCategoryId(), variant.getId()));
            }
        }

        archiveIfUnsellable();
    }

    public List<Id> markVariantsDeletedSilently(Collection<Id> variantIds) {
        if (variantIds == null || variantIds.isEmpty()) {
            return List.of();
        }
        Set<Id> removalIds = new HashSet<>(variantIds.size());
        for (Id id : variantIds) {
            if (id != null) {
                removalIds.add(id);
            }
        }
        ensureLastActiveVariantIsNotRemoved(removalIds);
        List<Id> markedIds = new ArrayList<>();
        for (ProductVariant variant : this.variants) {
            if (variant.isActive() && removalIds.contains(variant.getId())) {
                variant.markAsDeleted();
                markedIds.add(variant.getId());
            }
        }
        return List.copyOf(markedIds);
    }

    public void restoreSnapshot(
            ProductMetadata previousMetadata,
            ProductStatus previousStatus,
            List<Description> previousDescriptions,
            List<ProductMedia> previousMedias,
            List<ProductVariant> previousVariants
    ) {
        Objects.requireNonNull(previousMetadata, "previousMetadata");
        List<Description> normalizedDescriptions = previousDescriptions == null
                ? List.of()
                : new ArrayList<>(previousDescriptions);
        List<ProductMedia> normalizedMedias = previousMedias == null
                ? List.of()
                : new ArrayList<>(previousMedias);
        List<ProductVariant> normalizedVariants = previousVariants == null
                ? List.of()
                : new ArrayList<>(previousVariants);

        ProductMetadata currentMetadata = metadata();
        boolean metadataChanged = !Objects.equals(currentMetadata, previousMetadata);
        Id previousCategoryId = previousMetadata.categoryId();
        boolean categoryChanged = !Objects.equals(this.categoryId, previousCategoryId);
        Id oldCategoryId = this.categoryId;

        ProductStatus targetStatus = previousStatus == null ? ProductStatus.DRAFT : previousStatus;
        ProductStatus oldStatus = this.status;
        boolean statusChanged = !Objects.equals(oldStatus, targetStatus);

        boolean descriptionsChanged = !Objects.equals(this.descriptions, normalizedDescriptions);
        boolean mediasChanged = !Objects.equals(this.medias, normalizedMedias);

        Map<Id, ProductVariant> currentVariantsById = new LinkedHashMap<>();
        for (ProductVariant variant : this.variants) {
            currentVariantsById.put(variant.getId(), variant);
        }

        this.name = previousMetadata.name();
        this.categoryId = previousCategoryId;
        this.listingCondition = previousMetadata.condition();
        this.slug = previousMetadata.slug();
        this.status = targetStatus;

        this.descriptions.clear();
        this.descriptions.addAll(normalizedDescriptions);

        this.medias.clear();
        this.medias.addAll(normalizedMedias);

        this.variants.clear();
        this.variants.addAll(normalizedVariants);

        if (categoryChanged) {
            super.addEvent(new CategoryChangedEvent(oldCategoryId, this.categoryId, this.getId()));
        }
        if (metadataChanged || descriptionsChanged || mediasChanged) {
            super.addEvent(new ProductUpdatedEvent(this.getId(), this.name, this.categoryId));
        }
        if (mediasChanged) {
            super.addEvent(new ProductMediaChangedEvent(this.getId()));
        }
        if (statusChanged) {
            String oldStatusName = oldStatus == null ? ProductStatus.DRAFT.name() : oldStatus.name();
            super.addEvent(new ProductStatusChangedEvent(this.getId(), oldStatusName, targetStatus.name()));
        }

        for (ProductVariant previousVariant : normalizedVariants) {
            Id variantId = previousVariant.getId();
            ProductVariant currentVariant = currentVariantsById.get(variantId);
            if (currentVariant == null) {
                super.addEvent(new ProductVariantRestoredEvent(this.getId(), variantId));
                continue;
            }
            if (currentVariant.isDeleted() && previousVariant.isActive()) {
                super.addEvent(new ProductVariantRestoredEvent(this.getId(), variantId));
            }
            boolean detailsChanged = !Objects.equals(currentVariant.getSku(), previousVariant.getSku())
                    || currentVariant.isManageInventory() != previousVariant.isManageInventory();
            if (detailsChanged) {
                super.addEvent(new ProductVariantChangeEvent(
                        this.getId(),
                        variantId,
                        previousVariant.getSku(),
                        previousVariant.isManageInventory()
                ));
            }
        }
    }

    public ProductMetadata metadata() {
        return new ProductMetadata(
                name, categoryId, listingCondition, slug
        );
    }

    public void updateMetadata(ProductMetadata next) {
        Objects.requireNonNull(next);

        if (metadata().equals(next)) {
            return;
        }

        if (!Objects.equals(this.categoryId, next.categoryId())) {
            changeCategory(next.categoryId());
        }

        this.name = next.name();
        this.listingCondition = next.condition();
        this.slug = next.slug();

        addEvent(new ProductUpdatedEvent(getId(), this.name, this.categoryId));
    }

    public void replaceDescriptions(List<Description> descriptions) {
        List<Description> normalizedDescriptions = descriptions == null
                ? List.of()
                : new ArrayList<>(descriptions);

        if (Objects.equals(this.descriptions, normalizedDescriptions)) {
            return;
        }

        this.descriptions.clear();
        this.descriptions.addAll(normalizedDescriptions);
        super.addEvent(new ProductUpdatedEvent(this.getId(), this.name, this.categoryId));
    }

    public void replaceMedias(List<ProductMedia> medias) {
        List<ProductMedia> normalizedMedias = medias == null
                ? List.of()
                : new ArrayList<>(medias);

        if (Objects.equals(this.medias, normalizedMedias)) {
            return;
        }

        this.medias.clear();
        this.medias.addAll(normalizedMedias);
        pruneVariantMediaNotOwnedByProduct();
        super.addEvent(new ProductMediaChangedEvent(this.getId()));
        super.addEvent(new ProductUpdatedEvent(this.getId(), this.name, this.categoryId));
    }

    public void applyVariantMedia(Id variantId, Collection<Id> mediaIds, Id thumbnailMediaId) {
        ProductVariant variant = findVariantById(variantId).orElseThrow(() ->
                new CatalogDomainValidationException(
                        new CatalogDomainError.VariantNotFound(variantId == null ? null : variantId.getValue()),
                        "Variant not found: " + variantId
                )
        );
        variant.replaceMedia(mediaIds, thumbnailMediaId);
        super.addEvent(new VariantMediaChangedEvent(this.getId(), variantId));
    }

    private void pruneVariantMediaNotOwnedByProduct() {
        Set<Id> owned = new HashSet<>();
        for (ProductMedia media : this.medias) {
            if (media.getId() != null) {
                owned.add(media.getId());
            }
        }
        for (ProductVariant variant : this.variants) {
            variant.retainOwnedMedia(owned);
        }
    }

    public boolean isVisibleOnStorefront() {
        return this.status == ProductStatus.ACTIVE && !this.getActiveVariants().isEmpty();
    }

    public void changeStatus(ProductStatus newStatus) {
        Objects.requireNonNull(newStatus);
        if (Objects.equals(this.status, newStatus)) return;

        if (!this.status.canTransitionTo(newStatus)) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.InvalidProductStatusTransition(this.status.name(), newStatus.name()),
                    "Invalid status transition from " + this.status + " to " + newStatus + "."
            );
        }

        if (newStatus == ProductStatus.ACTIVE) {
            ensurePublishable();
        }

        ProductStatus old = this.status;
        this.status = newStatus;
        super.addEvent(new ProductStatusChangedEvent(this.getId(), old.name(), newStatus.name()));
    }

    public void publish() {
        changeStatus(ProductStatus.ACTIVE);
    }

    public void suspend(String reason) {
        changeStatus(ProductStatus.SUSPENDED);
        super.addEvent(new ProductSuspendedEvent(this.getId(), reason));
    }

    public void restore() {
        changeStatus(ProductStatus.DRAFT);
        super.addEvent(new ProductRestoredEvent(this.getId()));
    }

    public void delete() {
        if (this.status == ProductStatus.ARCHIVED) {
            super.addEvent(new ProductDeletedEvent(
                    this.getId(),
                    this.getCategoryId(),
                    this.variants.stream().map(Entity::getId).toList()
            ));
            return;
        }
        changeStatus(ProductStatus.ARCHIVED);
        super.addEvent(new ProductDeletedEvent(
                this.getId(),
                this.getCategoryId(),
                this.variants.stream().map(Entity::getId).toList()
        ));
    }

    public void archiveIfUnsellable() {
        if (this.status == ProductStatus.ACTIVE && this.getActiveVariants().isEmpty()) {
            changeStatus(ProductStatus.ARCHIVED);
        }
    }

    public void ensurePublishable() {
        if (this.descriptions.isEmpty() || this.medias.isEmpty()) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.ListingIncomplete(),
                    "Listing is incomplete."
            );
        }
        if (this.getActiveVariants().isEmpty()) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.ProductActivationRequiresActiveVariants(),
                    "Cannot activate product without active variants."
            );
        }
    }

    private void ensureLastActiveVariantIsNotRemoved(Set<Id> candidateVariantIds) {
        if (candidateVariantIds == null || candidateVariantIds.isEmpty()) {
            return;
        }

        long activeVariantsToDelete = this.variants.stream()
                .filter(ProductVariant::isActive)
                .filter(variant -> candidateVariantIds.contains(variant.getId()))
                .count();

        if (activeVariantsToDelete <= 0 || this.getActiveVariants().size() - activeVariantsToDelete > 0) {
            return;
        }

        Id protectedVariantId = this.variants.stream()
                .filter(ProductVariant::isActive)
                .filter(variant -> candidateVariantIds.contains(variant.getId()))
                .map(Entity::getId)
                .findFirst()
                .orElse(null);

        throw new CatalogDomainValidationException(
                new CatalogDomainError.CannotDeleteLastActiveVariant(
                        protectedVariantId == null ? null : protectedVariantId.getValue()
                ),
                "Cannot delete the last active variant from a product."
        );
    }

    private static String generateSlug(String name) {
        if (name == null) {
            return null;
        }
        String s = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
        s = s.replaceAll("(^-+)|(-+$)", "");
        return s;
    }

    @Override
    public String toString() {
        String variants = this.variants.stream()
                .map(ProductVariant::toString)
                .reduce("", (a, b) -> a + "\n\t\t" + b);
        return "Product {" +
                "\n\tname='" + name + '\'' +
                "\n\tcategoryId=" + categoryId.getValue() +
                "\n\tvariants=[" + variants +
                "\n\t]" +
                "\n}";
    }
}
