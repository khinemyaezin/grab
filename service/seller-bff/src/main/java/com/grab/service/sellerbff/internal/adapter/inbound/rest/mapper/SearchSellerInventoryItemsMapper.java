package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.InventoryItemResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.internal.query.model.SellerInventoryQueries.SearchSellerInventoryItemsQuery;
import com.grab.service.sellerbff.port.outbound.SellerInventoryOutboundPort.InventoryItemOutboundResult;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class SearchSellerInventoryItemsMapper {

    public abstract SearchSellerInventoryItemsQuery toQuery(
            String merchantId,
            String sku,
            String locationId,
            String status,
            String variantId,
            int page,
            int size
    );

    public abstract List<InventoryItemResponse> toResponse(List<InventoryItemOutboundResult> results);
}
