package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper;

import com.catalog.application.model.write.UnpublishProductTargetsCommand;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.CreateSellableProductResult;
import com.grab.service.contract.event.workflow.sellableproduct.UnpublishTargetsUndo;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class UnpublishTargetsWorkflowMapper {

    public abstract UnpublishProductTargetsCommand toCommand(UnpublishTargetsUndo undoPayload);

    protected abstract UnpublishProductTargetsCommand.Target toCommandTarget(
            CreateSellableProductResult.PublishedTarget target
    );
}
