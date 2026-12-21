package com.merchant.adapter.persistence.entity;

import com.merchant.domain.enums.StorefrontStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "storefronts", indexes = {
        @Index(name = "idx_storefront_merchant", columnList = "merchant_id"),
        @Index(name = "idx_storefront_status", columnList = "status")
})
public class StorefrontEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private String uuid;

    @Column(name = "merchant_id", nullable = false, updatable = false)
    private String merchantId;

    @OneToOne(mappedBy = "storefront", fetch = FetchType.LAZY)
    private StorefrontChannelBrandEntity channelBrand;

    @OneToMany(mappedBy = "storefront", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<StorefrontSlugCooldownEntity> slugCooldowns = new ArrayList<>();

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(length = 500)
    private String bio;

    @Column(name = "logo_storage_key", length = 512)
    private String logoStorageKey;

    @Column(name = "logo_url", length = 1024)
    private String logoUrl;

    @Column(name = "banner_storage_key", length = 512)
    private String bannerStorageKey;

    @Column(name = "banner_url", length = 1024)
    private String bannerUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StorefrontStatus status;

    @Column(name = "is_default", nullable = false)
    private boolean defaultStorefront;

    @Column(name = "lifecycle_reason", length = 1000)
    private String lifecycleReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private long version;
}
