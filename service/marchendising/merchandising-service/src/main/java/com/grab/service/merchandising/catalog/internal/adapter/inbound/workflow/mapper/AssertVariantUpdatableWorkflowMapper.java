package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper;

import com.catalog.application.model.read.AssertVariantUpdatableQuery;
import com.catalog.application.model.read.AssertVariantUpdatableResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.AssertVariantUpdatableStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.AssertVariantUpdatableStepResult;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class AssertVariantUpdatableWorkflowMapper {

    public abstract AssertVariantUpdatableQuery toQuery(AssertVariantUpdatableStepRequest request);

    public abstract AssertVariantUpdatableStepResult toResponse(AssertVariantUpdatableResult result);
}
