package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper;

import com.catalog.application.model.write.PublishProductTargetsCommand;
import com.catalog.application.model.write.PublishProductTargetsResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishTargetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishedTarget;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class PublishTargetsWorkflowMapper {

    @Mapping(target = "bypassStatusCheck", constant = "false")
    public abstract PublishProductTargetsCommand toCommand(PublishTargetsStepRequest request);

    public abstract PublishTargetsStepResult toResponse(PublishProductTargetsResult result);

    protected abstract PublishProductTargetsCommand.Target toCommandTarget(
            PublishedTarget target
    );

    protected abstract PublishedTarget toResponseTarget(
            PublishProductTargetsResult.PublishedTarget target
    );
}
