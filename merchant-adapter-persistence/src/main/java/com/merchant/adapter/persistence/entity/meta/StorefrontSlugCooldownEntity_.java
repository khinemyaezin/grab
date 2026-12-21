package com.merchant.adapter.persistence.entity.meta;

import com.merchant.adapter.persistence.entity.StorefrontEntity;
import com.merchant.adapter.persistence.entity.StorefrontSlugCooldownEntity;
import jakarta.persistence.metamodel.SingularAttribute;
import jakarta.persistence.metamodel.StaticMetamodel;

import java.time.Instant;

@StaticMetamodel(StorefrontSlugCooldownEntity.class)
public class StorefrontSlugCooldownEntity_ {
    public static volatile SingularAttribute<StorefrontSlugCooldownEntity, String> slug;
    public static volatile SingularAttribute<StorefrontSlugCooldownEntity, StorefrontEntity> storefront;
    public static volatile SingularAttribute<StorefrontSlugCooldownEntity, String> storefrontUuid;
    public static volatile SingularAttribute<StorefrontSlugCooldownEntity, Instant> createdAt;
    public static volatile SingularAttribute<StorefrontSlugCooldownEntity, Instant> expiresAt;

    public static final String SLUG = "slug";
    public static final String STOREFRONT = "storefront";
    public static final String STOREFRONT_UUID = "storefrontUuid";
    public static final String CREATED_AT = "createdAt";
    public static final String EXPIRES_AT = "expiresAt";
}
