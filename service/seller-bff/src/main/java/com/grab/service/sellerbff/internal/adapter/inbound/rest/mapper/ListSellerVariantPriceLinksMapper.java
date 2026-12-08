package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.ListVariantPriceSetLinksRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.VariantPriceSetLinkResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.internal.query.model.SellerPricingQueries.ListSellerVariantPriceLinksQuery;
import com.grab.service.sellerbff.port.outbound.SellerPricingOutboundPort.VariantPriceSetLinkOutboundResult;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ListSellerVariantPriceLinksMapper {

    public abstract ListSellerVariantPriceLinksQuery toQuery(ListVariantPriceSetLinksRequest request);

    public abstract List<VariantPriceSetLinkResponse> toResponse(List<VariantPriceSetLinkOutboundResult> results);
}
