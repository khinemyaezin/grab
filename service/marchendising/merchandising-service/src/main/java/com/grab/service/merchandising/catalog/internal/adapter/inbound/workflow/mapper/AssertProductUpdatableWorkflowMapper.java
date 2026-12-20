package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper;

import com.catalog.application.model.read.AssertProductUpdatableQuery;
import com.catalog.application.model.read.AssertProductUpdatableResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.update.AssertProductUpdatableStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.update.AssertProductUpdatableStepResult;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class AssertProductUpdatableWorkflowMapper {

    public abstract AssertProductUpdatableQuery toQuery(AssertProductUpdatableStepRequest request);

    public abstract AssertProductUpdatableStepResult toResponse(AssertProductUpdatableResult result);

    protected abstract AssertProductUpdatableStepResult.VariantTrackingInfo toVariantTrackingInfo(
            AssertProductUpdatableResult.VariantTrackingInfo variant
    );
}
