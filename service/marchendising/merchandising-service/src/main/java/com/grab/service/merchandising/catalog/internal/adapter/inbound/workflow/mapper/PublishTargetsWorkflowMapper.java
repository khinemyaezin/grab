package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper;

import com.catalog.application.model.write.PublishProductTargetsCommand;
import com.catalog.application.model.write.PublishProductTargetsResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.CreateSellableProductResult;
import com.grab.service.contract.event.workflow.sellableproduct.PublishTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.PublishTargetsStepResult;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class PublishTargetsWorkflowMapper {

    public abstract PublishProductTargetsCommand toCommand(PublishTargetsStepRequest request);

    public abstract PublishTargetsStepResult toResponse(PublishProductTargetsResult result);

    protected abstract PublishProductTargetsCommand.Target toCommandTarget(
            CreateSellableProductResult.PublishedTarget target
    );

    protected abstract CreateSellableProductResult.PublishedTarget toResponseTarget(
            PublishProductTargetsResult.PublishedTarget target
    );
}
