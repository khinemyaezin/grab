package com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.create.DeletePriceSetsUndo;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.pricing.application.model.write.DeletePriceSetsBatchCommand;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class DeletePriceSetsWorkflowMapper {

    public abstract DeletePriceSetsBatchCommand toCommand(DeletePriceSetsUndo undoPayload);
}
