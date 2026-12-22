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
    @Mapping(target = "conditionNote", source = "request.conditionNote")
    @Mapping(target = "slug", source = "request.slug")
    @Mapping(target = "variantSync", expression = "java(null)")
    @Mapping(target = "status", expression = "java(null)")
    @Mapping(target = "deferVariantDeletion", constant = "false")
    @Mapping(target = "expectedProductVersion", source = "request.expectedProductVersion")
    public abstract UpdateProductCommand toCommand(String merchantId, String productId, UpdateProductHttpRequest request);

    public CatalogProductHttpResponse toResponse(UpdateProductResult result) {
        if (result == null) {
            return null;
        }
        List<CatalogVariantHttpResponse> variants = result.variants() != null
                ? result.variants().stream().map(v -> new CatalogVariantHttpResponse(
                        v.variantId(),
                        v.variantId(),
                        result.productId(),
                        result.name(),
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

        CatalogProductHttpResponse.Category category = result.categoryId() != null
                ? new CatalogProductHttpResponse.Category(result.categoryId(), null)
                : null;

        return new CatalogProductHttpResponse(
                result.productId(),
                result.name(),
                result.categoryId(),
                null,
                category,
                result.condition(),
                result.conditionNote(),
                result.status(),
                result.slug(),
                0L,
                List.of(),
                List.of(),
                variants,
                List.of()
        );
    }
}
