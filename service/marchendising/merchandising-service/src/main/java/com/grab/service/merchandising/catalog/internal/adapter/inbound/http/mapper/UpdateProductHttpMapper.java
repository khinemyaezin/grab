package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.write.UpdateProductCommand;
import com.catalog.application.model.write.UpdateProductResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.CatalogProductHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CatalogVariantHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.UpdateProductHttpRequest;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class UpdateProductHttpMapper {

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "productId", source = "productId")
    @Mapping(target = "name", source = "request.name")
    @Mapping(target = "categoryId", source = "request.categoryId")
    @Mapping(target = "condition", source = "request.condition")
    @Mapping(target = "slug", source = "request.slug")
    @Mapping(target = "variantSync", expression = "java(null)")
    @Mapping(target = "status", expression = "java(null)")
    public abstract UpdateProductCommand toCommand(String merchantId, String productId, UpdateProductHttpRequest request);

    public CatalogProductHttpResponse toResponse(UpdateProductResult result) {
        if (result == null) {
            return null;
        }
        List<CatalogVariantHttpResponse> variants = result.variants() != null
                ? result.variants().stream().map(v -> new CatalogVariantHttpResponse(
                        v.variantId(),
                        v.sku(),
                        result.status(),
                        null,
                        false
                )).toList()
                : List.of();

        return new CatalogProductHttpResponse(
                result.productId(),
                result.name(),
                result.categoryId(),
                null,
                result.condition(),
                result.status(),
                result.slug(),
                variants
        );
    }
}
