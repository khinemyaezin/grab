package com.grab.discovery.adapter.persistence.entity.meta;

import com.grab.discovery.adapter.persistence.entity.DiscoveryProductEntity;
import com.grab.discovery.adapter.persistence.entity.DiscoveryProductVariantEntity;
import jakarta.persistence.metamodel.SingularAttribute;
import jakarta.persistence.metamodel.StaticMetamodel;

@StaticMetamodel(DiscoveryProductVariantEntity.class)
public class DiscoveryProductVariantEntity_ {
    public static volatile SingularAttribute<DiscoveryProductVariantEntity, Long> id;
    public static volatile SingularAttribute<DiscoveryProductVariantEntity, DiscoveryProductEntity> discoveryProduct;
    public static volatile SingularAttribute<DiscoveryProductVariantEntity, String> variantId;
    public static volatile SingularAttribute<DiscoveryProductVariantEntity, String> sku;
    public static volatile SingularAttribute<DiscoveryProductVariantEntity, String> barcode;
    public static volatile SingularAttribute<DiscoveryProductVariantEntity, String> variantStatus;

    public static final String ID = "id";
    public static final String DISCOVERY_PRODUCT = "discoveryProduct";
    public static final String VARIANT_ID = "variantId";
    public static final String SKU = "sku";
    public static final String BARCODE = "barcode";
    public static final String VARIANT_STATUS = "variantStatus";
}
