package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.CreateSellableProductResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetCreateSellableProductWorkflowMapper;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.CreateSellableProductWorkflowResult;
import com.grab.service.sellerbff.internal.query.model.SellerWorkflowQueries.GetCreateSellableProductWorkflowQuery;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class SellerWorkflowQueryService {

    private final QueryBus queryBus;
    private final GetCreateSellableProductWorkflowMapper getMapper;

    public SellerWorkflowQueryService(
            @Qualifier("sellerQueryBus") QueryBus queryBus,
            GetCreateSellableProductWorkflowMapper getMapper
    ) {
        this.queryBus = queryBus;
        this.getMapper = getMapper;
    }

    public Optional<CreateSellableProductResponse> getCreateSellableProduct(String merchantId, String workflowId) {
        GetCreateSellableProductWorkflowQuery query = getMapper.toQuery(merchantId, workflowId);
        Optional<CreateSellableProductWorkflowResult> result = queryBus.dispatch(query);
        return result.map(getMapper::toResponse);
    }
}
