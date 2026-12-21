package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.read.GetProductQuery;
import com.catalog.application.model.read.GetProductResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.CatalogProductHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CatalogVariantHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetProductHttpMapper {

    public GetProductQuery toQuery(String merchantId, String productId) {
        if (merchantId == null || productId == null) {
            return null;
        }
        return new GetProductQuery(merchantId, productId);
    }

    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "category", source = "category")
    public abstract CatalogProductHttpResponse toResponse(GetProductResult result);

    @Mapping(target = "variantId", source = "id")
    @Mapping(target = "productId", ignore = true)
    @Mapping(target = "productName", ignore = true)
    @Mapping(target = "productVersion", constant = "0L")
    @Mapping(target = "status", source = "status")
    protected abstract CatalogVariantHttpResponse toVariantResponse(GetProductResult.Variant variant);
}
