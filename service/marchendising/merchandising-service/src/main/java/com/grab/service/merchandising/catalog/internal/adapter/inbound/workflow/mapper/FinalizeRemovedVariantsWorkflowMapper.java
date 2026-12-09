package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper;

import com.catalog.application.model.write.FinalizeRemovedVariantsCommand;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.update.FinalizeRemovedVariantsStepRequest;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class FinalizeRemovedVariantsWorkflowMapper {

    public abstract FinalizeRemovedVariantsCommand toCommand(FinalizeRemovedVariantsStepRequest request);
}
