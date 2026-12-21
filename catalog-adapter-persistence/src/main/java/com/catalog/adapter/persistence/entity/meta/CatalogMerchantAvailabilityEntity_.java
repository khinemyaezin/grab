package com.catalog.adapter.persistence.entity.meta;

import com.catalog.adapter.persistence.entity.CatalogMerchantAvailabilityEntity;
import jakarta.persistence.metamodel.SingularAttribute;
import jakarta.persistence.metamodel.StaticMetamodel;

import java.time.Instant;

@StaticMetamodel(CatalogMerchantAvailabilityEntity.class)
public class CatalogMerchantAvailabilityEntity_ {
    public static volatile SingularAttribute<CatalogMerchantAvailabilityEntity, String> merchantId;
    public static volatile SingularAttribute<CatalogMerchantAvailabilityEntity, String> status;
    public static volatile SingularAttribute<CatalogMerchantAvailabilityEntity, String> merchantType;
    public static volatile SingularAttribute<CatalogMerchantAvailabilityEntity, Instant> updatedAt;

    public static final String MERCHANT_ID = "merchantId";
    public static final String STATUS = "status";
    public static final String MERCHANT_TYPE = "merchantType";
    public static final String UPDATED_AT = "updatedAt";
}
