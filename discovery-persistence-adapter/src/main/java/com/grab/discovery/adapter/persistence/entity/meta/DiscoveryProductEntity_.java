package com.grab.discovery.adapter.persistence.entity.meta;

import com.grab.discovery.adapter.persistence.entity.DiscoveryProductEntity;
import jakarta.persistence.metamodel.SingularAttribute;
import jakarta.persistence.metamodel.StaticMetamodel;

import java.time.Instant;

@StaticMetamodel(DiscoveryProductEntity.class)
public class DiscoveryProductEntity_ {
    public static volatile SingularAttribute<DiscoveryProductEntity, Long> id;
    public static volatile SingularAttribute<DiscoveryProductEntity, Long> version;
    public static volatile SingularAttribute<DiscoveryProductEntity, String> salesChannelId;
    public static volatile SingularAttribute<DiscoveryProductEntity, String> productId;
    public static volatile SingularAttribute<DiscoveryProductEntity, String> merchantId;
    public static volatile SingularAttribute<DiscoveryProductEntity, String> sellerType;
    public static volatile SingularAttribute<DiscoveryProductEntity, String> categoryId;
    public static volatile SingularAttribute<DiscoveryProductEntity, String> title;
    public static volatile SingularAttribute<DiscoveryProductEntity, String> slug;
    public static volatile SingularAttribute<DiscoveryProductEntity, String> description;
    public static volatile SingularAttribute<DiscoveryProductEntity, String> thumbnail;
    public static volatile SingularAttribute<DiscoveryProductEntity, String> condition;
    public static volatile SingularAttribute<DiscoveryProductEntity, String> conditionNote;
    public static volatile SingularAttribute<DiscoveryProductEntity, String> productStatus;
    public static volatile SingularAttribute<DiscoveryProductEntity, Boolean> published;
    public static volatile SingularAttribute<DiscoveryProductEntity, Boolean> channelEnabled;
    public static volatile SingularAttribute<DiscoveryProductEntity, Boolean> hasStock;
    public static volatile SingularAttribute<DiscoveryProductEntity, Instant> updatedAt;

    public static final String ID = "id";
    public static final String VERSION = "version";
    public static final String SALES_CHANNEL_ID = "salesChannelId";
    public static final String PRODUCT_ID = "productId";
    public static final String MERCHANT_ID = "merchantId";
    public static final String SELLER_TYPE = "sellerType";
    public static final String CATEGORY_ID = "categoryId";
    public static final String TITLE = "title";
    public static final String SLUG = "slug";
    public static final String DESCRIPTION = "description";
    public static final String THUMBNAIL = "thumbnail";
    public static final String CONDITION = "condition";
    public static final String CONDITION_NOTE = "conditionNote";
    public static final String PRODUCT_STATUS = "productStatus";
    public static final String PUBLISHED = "published";
    public static final String CHANNEL_ENABLED = "channelEnabled";
    public static final String HAS_STOCK = "hasStock";
    public static final String UPDATED_AT = "updatedAt";
}
