package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateSellableProductRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateProductVariantRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateSellableProductRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.CreateSellableProductResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.UpdateProductVariantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.UpdateSellableProductResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.StartCreateSellableProductWorkflowMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.StartUpdateProductVariantWorkflowMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.StartUpdateSellableProductWorkflowMapper;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.CreateSellableProductWorkflowResult;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.StartCreateSellableProductWorkflowCommand;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.StartUpdateProductVariantWorkflowCommand;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.StartUpdateSellableProductWorkflowCommand;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.UpdateProductVariantWorkflowResult;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.UpdateSellableProductWorkflowResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class SellerWorkflowCommandService {

    private final CommandBus commandBus;
    private final StartCreateSellableProductWorkflowMapper startCreateMapper;
    private final StartUpdateSellableProductWorkflowMapper startUpdateMapper;
    private final StartUpdateProductVariantWorkflowMapper startUpdateVariantMapper;

    public SellerWorkflowCommandService(
            @Qualifier("sellerCommandBus") CommandBus commandBus,
            StartCreateSellableProductWorkflowMapper startCreateMapper,
            StartUpdateSellableProductWorkflowMapper startUpdateMapper,
            StartUpdateProductVariantWorkflowMapper startUpdateVariantMapper
    ) {
        this.commandBus = commandBus;
        this.startCreateMapper = startCreateMapper;
        this.startUpdateMapper = startUpdateMapper;
        this.startUpdateVariantMapper = startUpdateVariantMapper;
    }

    public CreateSellableProductResponse startCreateSellableProduct(
            String merchantId,
            String actorId,
            CreateSellableProductRequest request
    ) {
        StartCreateSellableProductWorkflowCommand command = startCreateMapper.toCommand(merchantId, actorId, request);
        CreateSellableProductWorkflowResult result = commandBus.dispatch(command);
        return startCreateMapper.toResponse(result);
    }

    public UpdateSellableProductResponse startUpdateSellableProduct(
            String merchantId,
            String actorId,
            UpdateSellableProductRequest request
    ) {
        StartUpdateSellableProductWorkflowCommand command = startUpdateMapper.toCommand(merchantId, actorId, request);
        UpdateSellableProductWorkflowResult result = commandBus.dispatch(command);
        return startUpdateMapper.toResponse(result);
    }

    public UpdateProductVariantResponse startUpdateProductVariant(
            String merchantId,
            String actorId,
            UpdateProductVariantRequest request
    ) {
        StartUpdateProductVariantWorkflowCommand command = startUpdateVariantMapper.toCommand(
                merchantId,
                actorId,
                request
        );
        UpdateProductVariantWorkflowResult result = commandBus.dispatch(command);
        return startUpdateVariantMapper.toResponse(result);
    }
}
