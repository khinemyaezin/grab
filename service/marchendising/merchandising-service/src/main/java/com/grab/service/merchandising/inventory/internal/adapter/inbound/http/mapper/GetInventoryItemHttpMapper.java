package com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.inventory.InventoryItemHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.inventory.application.model.read.GetInventoryQuery;
import com.inventory.application.model.read.GetInventoryResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetInventoryItemHttpMapper {

    public abstract GetInventoryQuery toQuery(String itemId);

    public abstract InventoryItemHttpResponse toResponse(GetInventoryResult result);
}
