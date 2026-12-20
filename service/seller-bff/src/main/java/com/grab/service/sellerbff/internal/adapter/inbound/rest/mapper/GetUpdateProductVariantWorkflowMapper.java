package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.UpdateProductVariantResponse;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.UpdateProductVariantWorkflowResult;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.internal.query.model.SellerWorkflowQueries.GetUpdateProductVariantWorkflowQuery;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetUpdateProductVariantWorkflowMapper {

    public abstract GetUpdateProductVariantWorkflowQuery toQuery(String merchantId, String workflowId);

    public abstract UpdateProductVariantResponse toResponse(UpdateProductVariantWorkflowResult result);
}
