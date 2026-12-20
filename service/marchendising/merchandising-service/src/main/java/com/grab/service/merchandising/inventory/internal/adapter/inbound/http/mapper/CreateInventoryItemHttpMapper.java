package com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.inventory.CreateInventoryItemHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.InventoryItemHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.inventory.application.model.write.CreateInventoryCommand;
import com.inventory.application.model.write.InventoryItemResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CreateInventoryItemHttpMapper {

    public abstract CreateInventoryCommand toCommand(CreateInventoryItemHttpRequest request);

    @Mapping(target = "productName", ignore = true)
    @Mapping(target = "locationCode", ignore = true)
    @Mapping(target = "locationName", ignore = true)
    public abstract InventoryItemHttpResponse toResponse(InventoryItemResult result);
}
