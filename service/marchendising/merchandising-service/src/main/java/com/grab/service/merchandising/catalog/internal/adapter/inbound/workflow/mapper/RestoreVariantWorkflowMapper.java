package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper;

import com.catalog.application.model.write.RestoreVariantCommand;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.RestoreVariantUndo;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class RestoreVariantWorkflowMapper {

    public abstract RestoreVariantCommand toCommand(RestoreVariantUndo undoPayload);
}
