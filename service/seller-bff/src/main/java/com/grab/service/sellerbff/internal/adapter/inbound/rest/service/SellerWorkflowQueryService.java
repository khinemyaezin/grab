package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.CreateSellableProductResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.UpdateProductVariantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.UpdateSellableProductResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetCreateSellableProductWorkflowMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetUpdateProductVariantWorkflowMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetUpdateSellableProductWorkflowMapper;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.CreateSellableProductWorkflowResult;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.UpdateProductVariantWorkflowResult;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.UpdateSellableProductWorkflowResult;
import com.grab.service.sellerbff.internal.query.model.SellerWorkflowQueries.GetCreateSellableProductWorkflowQuery;
import com.grab.service.sellerbff.internal.query.model.SellerWorkflowQueries.GetUpdateProductVariantWorkflowQuery;
import com.grab.service.sellerbff.internal.query.model.SellerWorkflowQueries.GetUpdateSellableProductWorkflowQuery;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class SellerWorkflowQueryService {

    private final QueryBus queryBus;
    private final GetCreateSellableProductWorkflowMapper getCreateMapper;
    private final GetUpdateSellableProductWorkflowMapper getUpdateMapper;
    private final GetUpdateProductVariantWorkflowMapper getUpdateVariantMapper;

    public SellerWorkflowQueryService(
            @Qualifier("sellerQueryBus") QueryBus queryBus,
            GetCreateSellableProductWorkflowMapper getCreateMapper,
            GetUpdateSellableProductWorkflowMapper getUpdateMapper,
            GetUpdateProductVariantWorkflowMapper getUpdateVariantMapper
    ) {
        this.queryBus = queryBus;
        this.getCreateMapper = getCreateMapper;
        this.getUpdateMapper = getUpdateMapper;
        this.getUpdateVariantMapper = getUpdateVariantMapper;
    }

    public Optional<CreateSellableProductResponse> getCreateSellableProduct(String merchantId, String workflowId) {
        GetCreateSellableProductWorkflowQuery query = getCreateMapper.toQuery(merchantId, workflowId);
        Optional<CreateSellableProductWorkflowResult> result = queryBus.dispatch(query);
        return result.map(getCreateMapper::toResponse);
    }

    public Optional<UpdateSellableProductResponse> getUpdateSellableProduct(String merchantId, String workflowId) {
        GetUpdateSellableProductWorkflowQuery query = getUpdateMapper.toQuery(merchantId, workflowId);
        Optional<UpdateSellableProductWorkflowResult> result = queryBus.dispatch(query);
        return result.map(getUpdateMapper::toResponse);
    }

    public Optional<UpdateProductVariantResponse> getUpdateProductVariant(String merchantId, String workflowId) {
        GetUpdateProductVariantWorkflowQuery query = getUpdateVariantMapper.toQuery(merchantId, workflowId);
        Optional<UpdateProductVariantWorkflowResult> result = queryBus.dispatch(query);
        return result.map(getUpdateVariantMapper::toResponse);
    }
}
