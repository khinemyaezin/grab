package com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertStockPathsStepRequest;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.inventory.application.model.read.AssertChannelStockPathsQuery;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class AssertStockPathsWorkflowMapper {

    public abstract AssertChannelStockPathsQuery toQuery(AssertStockPathsStepRequest request);
}
