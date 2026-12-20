package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.UpdateSellableProductResponse;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.UpdateSellableProductWorkflowResult;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.internal.query.model.SellerWorkflowQueries.GetUpdateSellableProductWorkflowQuery;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetUpdateSellableProductWorkflowMapper {

    public abstract GetUpdateSellableProductWorkflowQuery toQuery(String merchantId, String workflowId);

    public abstract UpdateSellableProductResponse toResponse(UpdateSellableProductWorkflowResult result);
}
