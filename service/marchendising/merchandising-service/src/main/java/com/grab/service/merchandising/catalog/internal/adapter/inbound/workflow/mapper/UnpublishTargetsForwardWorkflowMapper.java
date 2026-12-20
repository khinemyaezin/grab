package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper;

import com.catalog.application.model.write.UnpublishProductTargetsCommand;
import com.catalog.application.model.write.UnpublishProductTargetsResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishedTarget;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepResult;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class UnpublishTargetsForwardWorkflowMapper {

    public abstract UnpublishProductTargetsCommand toCommand(UnpublishTargetsStepRequest request);

    public abstract UnpublishTargetsStepResult toResponse(UnpublishProductTargetsResult result);

    protected abstract UnpublishProductTargetsCommand.Target toCommandTarget(
            PublishedTarget target
    );

    protected abstract PublishedTarget toResponseTarget(
            UnpublishProductTargetsResult.UnpublishedTarget target
    );
}
