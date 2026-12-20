package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.VariationMatrixRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.VariationMatrixResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.internal.query.model.SellerProductQueries.GenerateVariationMatrixQuery;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.VariationMatrixOutboundResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GenerateVariationMatrixMapper {

    public abstract GenerateVariationMatrixQuery toQuery(VariationMatrixRequest request);

    public abstract VariationMatrixResponse toResponse(VariationMatrixOutboundResult result);
}
