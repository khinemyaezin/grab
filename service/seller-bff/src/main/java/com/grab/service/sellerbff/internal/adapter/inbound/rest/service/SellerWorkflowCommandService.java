package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateSellableProductRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.CreateSellableProductResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.StartCreateSellableProductWorkflowMapper;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.CreateSellableProductWorkflowResult;
import com.grab.service.sellerbff.internal.command.model.SellerWorkflowCommands.StartCreateSellableProductWorkflowCommand;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class SellerWorkflowCommandService {

    private final CommandBus commandBus;
    private final StartCreateSellableProductWorkflowMapper startMapper;

    public SellerWorkflowCommandService(
            @Qualifier("sellerCommandBus") CommandBus commandBus,
            StartCreateSellableProductWorkflowMapper startMapper
    ) {
        this.commandBus = commandBus;
        this.startMapper = startMapper;
    }

    public CreateSellableProductResponse startCreateSellableProduct(
            String merchantId,
            String actorId,
            CreateSellableProductRequest request
    ) {
        StartCreateSellableProductWorkflowCommand command = startMapper.toCommand(merchantId, actorId, request);
        CreateSellableProductWorkflowResult result = commandBus.dispatch(command);
        return startMapper.toResponse(result);
    }
}
