package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.read.GetVariantQuery;
import com.catalog.application.model.read.GetVariantResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.CatalogVariantHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetVariantHttpMapper {

    public GetVariantQuery toQuery(String merchantId, String productId, String variantId) {
        if (merchantId == null || productId == null || variantId == null) {
            return null;
        }
        return new GetVariantQuery(merchantId, productId, variantId);
    }

    @Mapping(target = "id", source = "variantId")
    @Mapping(target = "variantId", source = "variantId")
    @Mapping(target = "productId", source = "productId")
    @Mapping(target = "productName", source = "productName")
    @Mapping(target = "productVersion", source = "productVersion")
    @Mapping(target = "version", source = "version")
    @Mapping(target = "publications", expression = "java(toPublications(result.salesChannelIds()))")
    public abstract CatalogVariantHttpResponse toResponse(GetVariantResult result);

    protected List<CatalogVariantHttpResponse.Publication> toPublications(List<String> salesChannelIds) {
        if (salesChannelIds == null || salesChannelIds.isEmpty()) {
            return List.of();
        }
        return salesChannelIds.stream()
                .map(CatalogVariantHttpResponse.Publication::new)
                .toList();
    }
}
