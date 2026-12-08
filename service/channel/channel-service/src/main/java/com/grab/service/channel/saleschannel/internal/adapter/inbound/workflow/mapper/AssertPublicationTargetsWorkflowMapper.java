package com.grab.service.channel.saleschannel.internal.adapter.inbound.workflow.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.channel.internal.config.CentralMapperConfig;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertPublicationTargetsStepRequest;
import com.saleschannel.application.model.read.AssertPublicationTargetsQuery;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class AssertPublicationTargetsWorkflowMapper {

    public abstract AssertPublicationTargetsQuery toQuery(AssertPublicationTargetsStepRequest request);
}
