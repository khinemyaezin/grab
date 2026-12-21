package com.merchant.adapter.persistence.entity.meta;

import com.merchant.adapter.persistence.entity.StorefrontChannelBrandEntity;
import com.merchant.adapter.persistence.entity.StorefrontEntity;
import com.merchant.domain.enums.StorefrontStatus;
import jakarta.persistence.metamodel.SingularAttribute;
import jakarta.persistence.metamodel.StaticMetamodel;

import java.time.Instant;

@StaticMetamodel(StorefrontEntity.class)
public class StorefrontEntity_ {
    public static volatile SingularAttribute<StorefrontEntity, Long> id;
    public static volatile SingularAttribute<StorefrontEntity, String> uuid;
    public static volatile SingularAttribute<StorefrontEntity, String> merchantId;
    public static volatile SingularAttribute<StorefrontEntity, StorefrontChannelBrandEntity> channelBrand;
    public static volatile SingularAttribute<StorefrontEntity, String> name;
    public static volatile SingularAttribute<StorefrontEntity, String> slug;
    public static volatile SingularAttribute<StorefrontEntity, StorefrontStatus> status;
    public static volatile SingularAttribute<StorefrontEntity, Boolean> defaultStorefront;
    public static volatile SingularAttribute<StorefrontEntity, String> lifecycleReason;
    public static volatile SingularAttribute<StorefrontEntity, Instant> createdAt;
    public static volatile SingularAttribute<StorefrontEntity, Instant> updatedAt;
    public static volatile SingularAttribute<StorefrontEntity, Long> version;

    public static final String ID = "id";
    public static final String UUID = "uuid";
    public static final String MERCHANT_ID = "merchantId";
    public static final String CHANNEL_BRAND = "channelBrand";
    public static final String NAME = "name";
    public static final String SLUG = "slug";
    public static final String STATUS = "status";
    public static final String DEFAULT_STOREFRONT = "defaultStorefront";
    public static final String LIFECYCLE_REASON = "lifecycleReason";
    public static final String CREATED_AT = "createdAt";
    public static final String UPDATED_AT = "updatedAt";
    public static final String VERSION = "version";
}
