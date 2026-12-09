package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper;

import com.catalog.application.model.read.AssertProductPublishableQuery;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertProductPublishableStepRequest;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class AssertProductPublishableWorkflowMapper {

    public abstract AssertProductPublishableQuery toQuery(AssertProductPublishableStepRequest request);
}
