package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.FacilityLocationResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.internal.query.model.SellerInventoryQueries.SearchSellerLocationsQuery;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.FacilityLocationOutboundResult;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class SearchSellerLocationsMapper {

    public abstract SearchSellerLocationsQuery toQuery(
            String merchantId,
            String query,
            String type,
            Boolean active,
            int page,
            int size
    );

    public abstract List<FacilityLocationResponse> toResponse(List<FacilityLocationOutboundResult> results);
}
