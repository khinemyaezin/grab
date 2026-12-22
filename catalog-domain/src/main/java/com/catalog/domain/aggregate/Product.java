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
import com.catalog.domain.policy.ListingConditionPolicy;
import com.catalog.domain.valueobject.ConditionNote;
import com.catalog.domain.valueobject.ListingCondition;
import com.catalog.domain.valueobject.ProductMetadata;
import com.catalog.domain.valueobject.ProductSlug;
import com.catalog.domain.valueobject.ProductStatus;
import com.catalog.domain.valueobject.ProductTitle;
import com.catalog.domain.valueobject.ProductVariation;
import com.catalog.domain.valueobject.Sku;
import com.grab.framework.domain.AggregateRoot;
import com.grab.framework.domain.Entity;
import com.grab.framework.id.Id;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public class Product extends AggregateRoot<Id> {
    private final List<ProductVariant> variants = new ArrayList<>();
    private final List<Description> descriptions = new ArrayList<>();
    private final List<ProductMedia> medias = new ArrayList<>();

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
    private boolean featured;

    @Getter
    private ListingCondition listingCondition;

    @Getter
    private String conditionNote;

    @Getter
    private final long version;

    public Product(
            Id id,
            Id merchantId,
            String name,
            Id categoryId,
            ListingCondition listingCondition,
            String conditionNote,
            ProductStatus status,
            String slug,
            List<Description> descriptions,
            List<ProductMedia> medias,
            List<ProductVariant> variants,
            long version
    ) {
        super(id);
        this.merchantId = Objects.requireNonNull(merchantId);
        ProductTitle validatedTitle = ProductTitle.of(name);
        this.name = validatedTitle.value();
        this.categoryId = Objects.requireNonNull(categoryId);
        this.listingCondition = ListingCondition.defaultIfNull(listingCondition);
        this.conditionNote = ConditionNote.normalizeNullable(conditionNote);
        this.status = status == null ? ProductStatus.DRAFT : status;
        ProductSlug resolvedSlug = (slug == null || slug.isBlank())
                ? ProductSlug.fromTitle(validatedTitle)
                : ProductSlug.of(slug);
        this.slug = resolvedSlug.value();
        if (descriptions != null) {
            this.descriptions.addAll(descriptions);
        }
        if (medias != null) {
            this.medias.addAll(normalizeMediaRanks(medias));
        }
        if (variants != null) {
            this.variants.addAll(variants);
        }
        this.version = version;
    }

    public static Product create(Id id, Id merchantId, String name, Id categoryId) {
        return create(id, merchantId, name, categoryId, ListingCondition.NEW, null, null, List.of(), List.of());
    }

    public static Product create(
            Id id,
            Id merchantId,
            String name,
            Id categoryId,
            ListingCondition condition,
            String conditionNote,
            String slug,
            List<Description> descriptions,
            List<ProductMedia> medias
    ) {
        ListingCondition resolvedCondition = condition == null ? ListingCondition.NEW : condition;
        ConditionNote validatedNote = ConditionNote.ofNullable(conditionNote);
        ListingConditionPolicy.validate(resolvedCondition, validatedNote);
        String normalizedNote = validatedNote == null ? null : validatedNote.value();
        return new Product(
                id,
                merchantId,
                name,
                categoryId,
                resolvedCondition,
                normalizedNote,
                ProductStatus.DRAFT,
                slug,
                descriptions,
                medias,
                List.of(),
                0L
        );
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
        if (sku == null || sku.isBlank()) {
            return Optional.empty();
        }
        Sku candidateSku = Sku.of(sku);
        return variants.stream()
                .filter(v -> v.getSkuValue().sameAs(candidateSku))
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

    public void addVariant(ProductVariant variant) throws CatalogDomainValidationException {
        addVariant(variant, this.variants.size());
    }

    public void addVariant(ProductVariant variant, int index) throws CatalogDomainValidationException {
        ensureNoDuplicateVariant(variant, -1);
        this.variants.add(index, variant);
        super.addEvent(new ProductVariantAddedEvent(
                this.getId(),
                variant.getId(),
                variant.getSku(),
                this.name,
                variant.isManageInventory()
        ));
    }

    private void ensureNoDuplicateVariant(ProductVariant candidate, int ignoredVariantIndex) {
        for (int i = 0; i < variants.size(); i++) {
            if (ignoredVariantIndex >= 0 && i == ignoredVariantIndex) {
                continue;
            }
            ProductVariant existing = variants.get(i);
            if (existing.getSkuValue().sameAs(candidate.getSkuValue())) {
                throw new CatalogDomainValidationException(
                        new CatalogDomainError.DuplicateSKU(candidate.getSku()),
                        "Duplicate variant with SKU: " + candidate.getSku()
                );
            }
            if (Objects.equals(existing.getVariations(), candidate.getVariations())) {
                throw new CatalogDomainValidationException(
                        new CatalogDomainError.DuplicateVariantCombination(),
                        "Duplicate variant option combination."
                );
            }
        }
    }

    public boolean updateVariant(ProductVariant existing, ProductVariant newVariant) {
        int index = variants.indexOf(existing);
        if (index == -1) {
            return false;
        }
        ensureNoDuplicateVariant(newVariant, index);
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
        this.listingCondition = ListingCondition.defaultIfNull(previousMetadata.condition());
        this.conditionNote = ConditionNote.normalizeNullable(previousMetadata.conditionNote());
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
                    || currentVariant.isManageInventory() != previousVariant.isManageInventory()
                    || !Objects.equals(currentVariant.getBarcode(), previousVariant.getBarcode());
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
                name, categoryId, listingCondition, conditionNote, slug
        );
    }

    public void updateMetadata(ProductMetadata next) {
        Objects.requireNonNull(next);
        ProductTitle validatedTitle = ProductTitle.of(next.name());
        ProductSlug validatedSlug = (next.slug() == null || next.slug().isBlank())
                ? ProductSlug.of(this.slug)
                : ProductSlug.of(next.slug());
        Id nextCategoryId = Objects.requireNonNull(next.categoryId());
        ListingCondition nextCondition = ListingCondition.defaultIfNull(next.condition());
        ConditionNote validatedConditionNote = ConditionNote.ofNullable(next.conditionNote());
        ListingConditionPolicy.validate(nextCondition, validatedConditionNote);
        String normalizedConditionNote = validatedConditionNote == null ? null : validatedConditionNote.value();
        ProductMetadata normalizedNext = new ProductMetadata(
                validatedTitle.value(),
                nextCategoryId,
                nextCondition,
                normalizedConditionNote,
                validatedSlug.value()
        );

        if (metadata().equals(normalizedNext)) {
            return;
        }

        if (!Objects.equals(this.categoryId, nextCategoryId)) {
            changeCategory(nextCategoryId);
        }

        this.name = validatedTitle.value();
        this.listingCondition = nextCondition;
        this.conditionNote = normalizedConditionNote;
        this.slug = validatedSlug.value();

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
        List<ProductMedia> normalizedMedias = normalizeMediaRanks(medias);

        if (Objects.equals(this.medias, normalizedMedias)) {
            return;
        }

        this.medias.clear();
        this.medias.addAll(normalizedMedias);
        pruneVariantMediaNotOwnedByProduct();
        super.addEvent(new ProductMediaChangedEvent(this.getId()));
        super.addEvent(new ProductUpdatedEvent(this.getId(), this.name, this.categoryId));
    }

    private static List<ProductMedia> normalizeMediaRanks(List<ProductMedia> rawMedias) {
        if (rawMedias == null || rawMedias.isEmpty()) {
            return List.of();
        }
        List<ProductMedia> sorted = new ArrayList<>(rawMedias);
        sorted.sort(Comparator.comparingInt(ProductMedia::getRank));
        List<ProductMedia> reindexed = new ArrayList<>(sorted.size());
        for (int i = 0; i < sorted.size(); i++) {
            ProductMedia media = sorted.get(i);
            reindexed.add(media.withRank(i));
        }
        return reindexed;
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
        restore(ProductStatus.DRAFT);
    }

    public void restore(ProductStatus targetStatus) {
        ProductStatus resolvedTarget = targetStatus == null ? ProductStatus.DRAFT : targetStatus;
        if (resolvedTarget != ProductStatus.DRAFT && resolvedTarget != ProductStatus.ACTIVE) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.InvalidRestoreTargetStatus(resolvedTarget.name()),
                    "Product can only be restored to DRAFT or ACTIVE."
            );
        }
        changeStatus(resolvedTarget);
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
        if (this.name == null || this.name.isBlank() || this.categoryId == null) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.ListingIncomplete(),
                    "Listing is incomplete."
            );
        }
        boolean hasNonBlankDescription = this.descriptions.stream()
                .anyMatch(d -> d != null && d.getDescription() != null && !d.getDescription().isBlank());
        if (!hasNonBlankDescription) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.ListingIncomplete(),
                    "Listing is incomplete."
            );
        }
        ConditionNote validatedNote = ConditionNote.ofNullable(this.conditionNote);
        ListingConditionPolicy.validate(this.listingCondition, validatedNote);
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
