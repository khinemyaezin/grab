package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.CreateSellableProductResponse;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.CreateSellableProductWorkflowResult;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.internal.query.model.SellerWorkflowQueries.GetCreateSellableProductWorkflowQuery;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetCreateSellableProductWorkflowMapper {

    public abstract GetCreateSellableProductWorkflowQuery toQuery(String merchantId, String workflowId);

    public abstract CreateSellableProductResponse toResponse(CreateSellableProductWorkflowResult result);
}
