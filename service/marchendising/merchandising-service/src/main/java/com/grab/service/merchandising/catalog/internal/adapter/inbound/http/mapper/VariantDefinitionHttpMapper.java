package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.read.GetVariantOptionsByNameQuery;
import com.catalog.application.model.read.GetVariantTypesByNameQuery;
import com.catalog.application.model.read.VariantOptionResult;
import com.catalog.application.model.read.VariantTypeResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.VariantOptionHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.VariantTypeHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class VariantDefinitionHttpMapper {

    public GetVariantTypesByNameQuery toTypesQuery(String name) {
        return new GetVariantTypesByNameQuery(name);
    }

    public GetVariantOptionsByNameQuery toOptionsQuery(String name, String variantTypeId) {
        return new GetVariantOptionsByNameQuery(name, variantTypeId);
    }

    public abstract VariantTypeHttpResponse toTypeResponse(VariantTypeResult.VariantTypeItem item);

    public abstract VariantOptionHttpResponse toOptionResponse(VariantOptionResult.VariantOptionItem item);
}
