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

    public GetProductBySlugQuery toQuery(String merchantId, String slug) {
        if (merchantId == null || slug == null) {
            return null;
        }
        return new GetProductBySlugQuery(merchantId, slug);
    }

    @Mapping(target = "categoryName", ignore = true)
    @Mapping(target = "category", expression = "java(toCategory(result.categoryId()))")
    @Mapping(target = "version", constant = "0L")
    public abstract CatalogProductHttpResponse toResponse(GetProductBySlugResult result);

    @Mapping(target = "variantId", source = "id")
    @Mapping(target = "productId", ignore = true)
    @Mapping(target = "productName", ignore = true)
    @Mapping(target = "productVersion", constant = "0L")
    @Mapping(target = "version", constant = "0L")
    @Mapping(target = "matrixKey", ignore = true)
    @Mapping(target = "publications", expression = "java(java.util.List.of())")
    protected abstract CatalogVariantHttpResponse toVariantResponse(GetProductBySlugResult.Variant variant);

    protected CatalogProductHttpResponse.Category toCategory(String categoryId) {
        if (categoryId == null) {
            return null;
        }
        return new CatalogProductHttpResponse.Category(categoryId, null);
    }
}
