package com.catalog.adapter.persistence.entity.meta;

import com.catalog.adapter.persistence.entity.MediaEntity;
import com.catalog.adapter.persistence.entity.ProductEntity;
import com.catalog.adapter.persistence.entity.ProductVariantEntity;
import jakarta.persistence.metamodel.SetAttribute;
import jakarta.persistence.metamodel.SingularAttribute;
import jakarta.persistence.metamodel.StaticMetamodel;

@StaticMetamodel(MediaEntity.class)
public class MediaEntity_ {
    public static volatile SingularAttribute<MediaEntity, Long> id;
    public static volatile SingularAttribute<MediaEntity, String> uuid;
    public static volatile SingularAttribute<MediaEntity, String> type;
    public static volatile SingularAttribute<MediaEntity, String> contentType;
    public static volatile SingularAttribute<MediaEntity, String> path;
    public static volatile SingularAttribute<MediaEntity, String> storageKey;
    public static volatile SingularAttribute<MediaEntity, String> url;
    public static volatile SingularAttribute<MediaEntity, Integer> rank;
    public static volatile SetAttribute<MediaEntity, ProductEntity> products;
    public static volatile SetAttribute<MediaEntity, ProductVariantEntity> productVariants;

    public static final String ID = "id";
    public static final String UUID = "uuid";
    public static final String TYPE = "type";
    public static final String CONTENT_TYPE = "contentType";
    public static final String PATH = "path";
    public static final String STORAGE_KEY = "storageKey";
    public static final String URL = "url";
    public static final String RANK = "rank";
    public static final String PRODUCTS = "products";
    public static final String PRODUCT_VARIANTS = "productVariants";
}
