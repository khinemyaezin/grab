package com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.inventory.StockMovementHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.inventory.application.model.read.GetInventoryMovementsQuery;
import com.inventory.application.model.read.GetInventoryMovementsResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.data.domain.PageRequest;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class, imports = PageRequest.class)
public abstract class GetInventoryMovementHttpMapper {

    @Mapping(target = "inventoryItemId", source = "itemId")
    @Mapping(target = "pageable", expression = "java(PageRequest.of(0, 1))")
    public abstract GetInventoryMovementsQuery toQuery(String itemId);

    public abstract StockMovementHttpResponse toResponse(GetInventoryMovementsResult result);
}
