package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.read.GetVariantQuery;
import com.catalog.application.model.read.GetVariantResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.CatalogVariantHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetVariantHttpMapper {

    public GetVariantQuery toQuery(String merchantId, String productId, String variantId) {
        if (merchantId == null || productId == null || variantId == null) {
            return null;
        }
        return new GetVariantQuery(merchantId, productId, variantId);
    }

    @Mapping(target = "id", source = "variantId")
    public abstract CatalogVariantHttpResponse toResponse(GetVariantResult result);
}
