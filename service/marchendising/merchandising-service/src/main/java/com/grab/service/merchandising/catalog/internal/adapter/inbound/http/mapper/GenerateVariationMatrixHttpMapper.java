package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.read.VariationMatrixQuery;
import com.catalog.application.model.read.VariationMatrixResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.VariationMatrixHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.VariationMatrixHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GenerateVariationMatrixHttpMapper {

    public abstract VariationMatrixQuery toQuery(VariationMatrixHttpRequest request);

    public abstract VariationMatrixHttpResponse toResponse(VariationMatrixResult result);
}
