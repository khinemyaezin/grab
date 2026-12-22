package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.write.CreateProductSetCommand;
import com.catalog.application.model.write.CreateProductSetResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.CatalogProductHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CatalogVariantHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CreateProductHttpRequest;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CreateProductHttpMapper {

    @Mapping(target = "merchantId", source = "request.merchantId")
    @Mapping(target = "product.name", source = "request.name")
    @Mapping(target = "product.categoryId", source = "request.categoryId")
    @Mapping(target = "product.condition", source = "request.condition")
    @Mapping(target = "product.conditionNote", source = "request.conditionNote")
    @Mapping(target = "product.slug", source = "request.slug")
    @Mapping(target = "product.status", source = "request.status")
    @Mapping(target = "product.variants", source = "request.variants")
    @Mapping(target = "variantTypes", expression = "java(java.util.List.of())")
    public abstract CreateProductSetCommand toCommand(CreateProductHttpRequest request);

    @Mapping(target = "variations", expression = "java(java.util.List.of())")
    protected abstract CreateProductSetCommand.Variant toCommandVariant(CreateProductHttpRequest.CreateVariantHttpRequest variant);

    public CatalogProductHttpResponse toResponse(CreateProductSetResult result, CreateProductHttpRequest request) {
        if (result == null) {
            return null;
        }
        List<CatalogVariantHttpResponse> variants = result.variants() != null
                ? result.variants().stream().map(v -> new CatalogVariantHttpResponse(
                        v.variantId(),
                        v.variantId(),
                        result.productId(),
                        request != null ? request.name() : null,
                        0L,
                        v.sku(),
                        null,
                        result.status(),
                        null,
                        false,
                        0L,
                        List.of(),
                        List.of(),
                        null,
                        List.of()
                )).toList()
                : List.of();

        String categoryId = request != null ? request.categoryId() : null;
        CatalogProductHttpResponse.Category category = categoryId != null
                ? new CatalogProductHttpResponse.Category(categoryId, null)
                : null;

        return new CatalogProductHttpResponse(
                result.productId(),
                request != null ? request.name() : null,
                categoryId,
                null,
                category,
                request != null ? request.condition() : null,
                request != null ? request.conditionNote() : null,
                result.status(),
                request != null ? request.slug() : null,
                0L,
                List.of(),
                List.of(),
                variants,
                List.of()
        );
    }
}
