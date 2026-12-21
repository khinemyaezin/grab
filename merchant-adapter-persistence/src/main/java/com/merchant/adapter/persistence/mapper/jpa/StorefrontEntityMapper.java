package com.merchant.adapter.persistence.mapper.jpa;

import com.grab.framework.mapper.IdMapper;
import com.merchant.adapter.persistence.entity.StorefrontEntity;
import com.merchant.domain.aggregate.Storefront;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class StorefrontEntityMapper {
    @Mapping(ignore = true, target = "id")
    @Mapping(ignore = true, target = "channelBrand")
    @Mapping(ignore = true, target = "slugCooldowns")
    @Mapping(ignore = true, target = "bio")
    @Mapping(ignore = true, target = "logoStorageKey")
    @Mapping(ignore = true, target = "logoUrl")
    @Mapping(ignore = true, target = "bannerStorageKey")
    @Mapping(ignore = true, target = "bannerUrl")
    @Mapping(source = "id", target = "uuid")
    @Mapping(source = "merchantId", target = "merchantId")
    @Mapping(source = "name.value", target = "name")
    @Mapping(source = "slug.value", target = "slug")
    @Mapping(source = "status", target = "status")
    @Mapping(source = "defaultStorefront", target = "defaultStorefront")
    @Mapping(source = "lifecycleReason.value", target = "lifecycleReason")
    @Mapping(source = "createdAt", target = "createdAt")
    @Mapping(source = "updatedAt", target = "updatedAt")
    @Mapping(source = "version", target = "version")
    public abstract void toEntity(Storefront source, @MappingTarget StorefrontEntity destination);
}
