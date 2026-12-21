package com.merchant.adapter.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "storefront_slug_cooldowns", indexes = {
        @Index(name = "idx_storefront_slug_cooldowns_expires_at", columnList = "expires_at"),
        @Index(name = "idx_storefront_slug_cooldowns_storefront_uuid", columnList = "storefront_uuid")
})
public class StorefrontSlugCooldownEntity {
    @Id
    @Column(nullable = false, length = 255)
    private String slug;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "storefront_id", nullable = false)
    private StorefrontEntity storefront;

    @Column(name = "storefront_uuid", nullable = false)
    private String storefrontUuid;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
}
