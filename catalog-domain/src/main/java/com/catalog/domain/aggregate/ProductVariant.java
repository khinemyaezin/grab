package com.catalog.domain.aggregate;

import com.catalog.domain.valueobject.Barcode;
import com.catalog.domain.valueobject.ProductVariantStatus;
import com.catalog.domain.valueobject.ProductVariation;
import com.catalog.domain.valueobject.Sku;
import com.grab.framework.domain.Entity;
import com.grab.framework.id.Id;
import lombok.Getter;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Getter
public class ProductVariant extends Entity<Id> {
    private final Sku skuValue;
    private final Barcode barcodeValue;
    private final Set<ProductVariation> variations;
    private final boolean manageInventory;
    private ProductVariantStatus status;
    private final LinkedHashSet<Id> mediaIds = new LinkedHashSet<>();
    private Id thumbnailMediaId;
    private final long version;

    public ProductVariant(
            Id id,
            String sku,
            String barcode,
            ProductVariantStatus status,
            List<ProductVariation> variations,
            boolean manageInventory,
            Collection<Id> mediaIds,
            Id thumbnailMediaId,
            long version
    ) {
        super(id);
        this.skuValue = Sku.of(sku);
        this.barcodeValue = Barcode.ofNullable(barcode);
        this.status = status;
        List<ProductVariation> safeVariations = variations == null ? List.of() : variations;
        this.variations = new LinkedHashSet<>(safeVariations);
        this.manageInventory = manageInventory;
        if (mediaIds != null) {
            this.mediaIds.addAll(mediaIds);
        }
        this.thumbnailMediaId = thumbnailMediaId;
        this.version = version;
    }

    public static ProductVariant create(Id id, String sku, List<ProductVariation> variations) {
        return create(id, sku, null, variations, false);
    }

    public static ProductVariant create(Id id, String sku, List<ProductVariation> variations, boolean manageInventory) {
        return create(id, sku, null, variations, manageInventory);
    }

    public static ProductVariant create(
            Id id,
            String sku,
            String barcode,
            List<ProductVariation> variations,
            boolean manageInventory
    ) {
        return new ProductVariant(id, sku, barcode, ProductVariantStatus.ACTIVE, variations, manageInventory, List.of(), null, 0L);
    }

    public String getSku() {
        return skuValue.value();
    }

    public String getBarcode() {
        return barcodeValue == null ? null : barcodeValue.value();
    }

    public String normalizedSku() {
        return skuValue.normalized();
    }

    public Set<Id> getMediaIds() {
        return Collections.unmodifiableSet(mediaIds);
    }

    void replaceMedia(Collection<Id> nextMediaIds, Id nextThumbnailMediaId) {
        this.mediaIds.clear();
        if (nextMediaIds != null) {
            this.mediaIds.addAll(nextMediaIds);
        }
        this.thumbnailMediaId = nextThumbnailMediaId;
    }

    void retainOwnedMedia(Set<Id> ownedMediaIds) {
        this.mediaIds.removeIf(id -> !ownedMediaIds.contains(id));
        if (this.thumbnailMediaId != null && !ownedMediaIds.contains(this.thumbnailMediaId)) {
            this.thumbnailMediaId = null;
        }
    }

    public void markAsDeleted() {
        this.status = ProductVariantStatus.DELETED;
    }

    public void activate() {
        this.status = ProductVariantStatus.ACTIVE;
    }

    public boolean isActive() {
        return this.status == ProductVariantStatus.ACTIVE;
    }

    public boolean isDeleted() {
        return this.status == ProductVariantStatus.DELETED;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ProductVariant that = (ProductVariant) o;
        return Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(getId());
    }

    @Override
    public String toString() {
        String optionName = variations.stream()
                .map(v -> v.getOptionId().getValue())
                .reduce("", (a, b) -> a + b);
        return this.getId() + " : " + this.skuValue.value() + " : " + optionName + " [" + status + "]";
    }
}
