package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.read.GetProductBySlugQuery;
import com.catalog.application.model.read.GetProductBySlugResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.CatalogProductHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CatalogVariantHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetProductBySlugHttpMapper {

    public GetProductBySlugQuery toQuery(String slug) {
        return slug != null ? new GetProductBySlugQuery(slug) : null;
    }

    @Mapping(target = "categoryName", ignore = true)
    public abstract CatalogProductHttpResponse toResponse(GetProductBySlugResult result);

    @Mapping(target = "matrixKey", ignore = true)
    protected abstract CatalogVariantHttpResponse toVariantResponse(GetProductBySlugResult.Variant variant);
}
