package com.merchant.adapter.persistence.mapper.jpa;

import com.grab.framework.id.Id;
import com.grab.framework.mapper.IdMapper;
import com.merchant.adapter.persistence.entity.StorefrontChannelBrandEntity;
import com.merchant.adapter.persistence.entity.StorefrontEntity;
import com.merchant.domain.aggregate.StorefrontChannelBrand;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.ObjectFactory;
import org.springframework.beans.factory.annotation.Autowired;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class StorefrontChannelBrandMapper {

    @Autowired
    protected IdMapper idMapper;

    @BeanMapping(ignoreByDefault = true)
    public abstract StorefrontChannelBrand toDomain(
            StorefrontChannelBrandEntity entity,
            StorefrontEntity storefront
    );

    @ObjectFactory
    protected StorefrontChannelBrand create(StorefrontChannelBrandEntity entity, StorefrontEntity storefront) {
        String storefrontUuid = storefront.getUuid();
        String salesChannelUuid = entity.getSalesChannelId();
        Id storefrontId = idMapper.map(storefrontUuid);
        Id salesChannelId = idMapper.map(salesChannelUuid);
        String compositeKey = StorefrontChannelBrand.compositeKey(storefrontId, salesChannelId);
        Id brandId = idMapper.map(compositeKey);
        return new StorefrontChannelBrand(brandId, storefrontId, salesChannelId);
    }
}
