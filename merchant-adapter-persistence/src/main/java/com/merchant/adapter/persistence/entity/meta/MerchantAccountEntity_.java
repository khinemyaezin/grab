package com.merchant.adapter.persistence.entity.meta;

import com.merchant.adapter.persistence.entity.MerchantAccountEntity;
import com.merchant.domain.enums.MerchantStatus;
import com.merchant.domain.enums.MerchantType;
import jakarta.persistence.metamodel.SingularAttribute;
import jakarta.persistence.metamodel.StaticMetamodel;

@StaticMetamodel(MerchantAccountEntity.class)
public class MerchantAccountEntity_ {
    public static volatile SingularAttribute<MerchantAccountEntity, String> uuid;
    public static volatile SingularAttribute<MerchantAccountEntity, MerchantStatus> status;
    public static volatile SingularAttribute<MerchantAccountEntity, MerchantType> type;

    public static final String UUID = "uuid";
    public static final String STATUS = "status";
    public static final String TYPE = "type";
}
