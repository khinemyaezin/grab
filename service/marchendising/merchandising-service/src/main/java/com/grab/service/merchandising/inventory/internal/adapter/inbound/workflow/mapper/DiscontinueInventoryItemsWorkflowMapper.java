package com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.create.DiscontinueInventoryUndo;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.inventory.application.model.write.DiscontinueInventoryItemsBatchCommand;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class DiscontinueInventoryItemsWorkflowMapper {

    public abstract DiscontinueInventoryItemsBatchCommand toCommand(DiscontinueInventoryUndo undoPayload);
}
