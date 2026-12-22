package com.catalog.adapter.persistence.entity;

import com.catalog.domain.valueobject.ProductStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Getter
@Entity
@Table(name = "product", uniqueConstraints = {
        @UniqueConstraint(name = "uq_product_merchant_slug", columnNames = {"merchant_id", "slug"})
})
public class ProductEntity implements Serializable {
    @Setter
    @Id
    @GeneratedValue(strategy = GenerationType.TABLE, generator = "TABLE_GEN")
    private Long id;

    @Setter
    @Column(name = "uuid", unique = true)
    private String uuid;

    @Setter
    @Column
    private String name;

    @Setter
    @Column(name = "merchant_id", nullable = false)
    private String merchantId;

    @Setter
    @Column(name = "featured", nullable = false)
    private boolean featured = false;

    @Getter
    @Setter
    @Column(name = "category_id", nullable = false)
    private String categoryId;

    @Setter
    @Column(name = "listing_condition", nullable = false)
    private String listingCondition = "NEW";

    @Setter
    @Column(name = "condition_note", length = 500)
    private String conditionNote;

    @Setter
    @Column(name = "moderation_note", length = 500)
    private String moderationNote;

    @ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE, CascadeType.REMOVE}, fetch = FetchType.LAZY)
    @JoinTable(name = "product_media", joinColumns = @JoinColumn(name = "product_id"), inverseJoinColumns = @JoinColumn(name = "media_id"))
    private Set<MediaEntity> medias = new LinkedHashSet<>();

    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL, mappedBy = "product", orphanRemoval = true)
    private Set<ProductDescriptionEntity> descriptions = new LinkedHashSet<>();

    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL, mappedBy = "product", orphanRemoval = true)
    private Set<ProductVariantEntity> productVariants = new LinkedHashSet<>();

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ProductStatus status = ProductStatus.DRAFT;

    @Setter
    @Column(name = "slug")
    private String slug;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @Setter
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Setter
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    public void prePersist() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = Instant.now();
    }

    public void addProductDescription(ProductDescriptionEntity productDescriptionEntity) {
        productDescriptionEntity.setProduct(this);
        descriptions.add(productDescriptionEntity);
    }

    public void clearDescriptions() {
        descriptions.clear();
    }

    public void addMedia(MediaEntity mediaEntity) {
        medias.add(mediaEntity);
    }

    public void clearMedias() {
        medias.clear();
    }

    public void addVariant(ProductVariantEntity productVariantEntity) {
        productVariantEntity.setProduct(this);
        if (this.merchantId != null) {
            productVariantEntity.setMerchantId(this.merchantId);
        }
        productVariants.add(productVariantEntity);
    }

}
