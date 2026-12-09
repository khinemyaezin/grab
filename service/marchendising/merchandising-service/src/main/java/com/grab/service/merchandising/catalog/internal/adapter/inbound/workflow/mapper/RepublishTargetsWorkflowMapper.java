package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper;

import com.catalog.application.model.write.PublishProductTargetsCommand;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishedTarget;
import com.grab.service.contract.event.workflow.sellableproduct.shared.RepublishTargetsUndo;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class RepublishTargetsWorkflowMapper {

    @Mapping(target = "bypassStatusCheck", constant = "true")
    public abstract PublishProductTargetsCommand toCommand(RepublishTargetsUndo undoPayload);

    protected abstract PublishProductTargetsCommand.Target toCommandTarget(PublishedTarget target);
}
