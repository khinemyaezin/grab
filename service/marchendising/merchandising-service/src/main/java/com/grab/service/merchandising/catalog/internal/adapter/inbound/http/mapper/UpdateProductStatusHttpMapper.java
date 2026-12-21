package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.write.UpdateProductStatusCommand;
import com.catalog.application.model.write.UpdateProductStatusResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.CatalogProductHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class UpdateProductStatusHttpMapper {

    public abstract UpdateProductStatusCommand toCommand(String merchantId, String productId, String status);

    @Mapping(target = "id", source = "productId")
    @Mapping(target = "status", source = "newStatus")
    @Mapping(target = "name", ignore = true)
    @Mapping(target = "categoryId", ignore = true)
    @Mapping(target = "categoryName", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "condition", ignore = true)
    @Mapping(target = "slug", ignore = true)
    @Mapping(target = "version", constant = "0L")
    @Mapping(target = "descriptions", expression = "java(java.util.List.of())")
    @Mapping(target = "medias", expression = "java(java.util.List.of())")
    @Mapping(target = "variants", expression = "java(java.util.List.of())")
    @Mapping(target = "variantTypes", expression = "java(java.util.List.of())")
    public abstract CatalogProductHttpResponse toResponse(UpdateProductStatusResult result);
}
