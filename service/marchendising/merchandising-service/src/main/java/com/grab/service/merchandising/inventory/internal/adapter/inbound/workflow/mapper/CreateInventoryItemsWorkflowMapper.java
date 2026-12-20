package com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepResult;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.inventory.application.model.write.CreateInventoryItemsBatchCommand;
import com.inventory.application.model.write.CreateInventoryItemsBatchResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CreateInventoryItemsWorkflowMapper {

    public abstract CreateInventoryItemsBatchCommand toCommand(CreateInventoryItemsStepRequest request);

    public abstract CreateInventoryItemsStepResult toResponse(CreateInventoryItemsBatchResult result);
}
