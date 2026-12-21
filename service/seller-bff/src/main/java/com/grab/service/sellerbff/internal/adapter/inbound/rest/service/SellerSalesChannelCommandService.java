package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreatePublishableKeyRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.PublishableKeyResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.CreateSellerPublishableKeyMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.RevokeSellerPublishableKeyMapper;
import com.grab.service.sellerbff.internal.command.model.SellerSalesChannelCommands.CreateSellerPublishableKeyCommand;
import com.grab.service.sellerbff.internal.command.model.SellerSalesChannelCommands.RevokeSellerPublishableKeyCommand;
import com.grab.service.sellerbff.port.outbound.SellerSalesChannelOutboundPort.PublishableKeyOutboundResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class SellerSalesChannelCommandService {

    private final CommandBus commandBus;
    private final CreateSellerPublishableKeyMapper createKeyMapper;
    private final RevokeSellerPublishableKeyMapper revokeKeyMapper;

    public SellerSalesChannelCommandService(
            @Qualifier("sellerCommandBus") CommandBus commandBus,
            CreateSellerPublishableKeyMapper createKeyMapper,
            RevokeSellerPublishableKeyMapper revokeKeyMapper
    ) {
        this.commandBus = commandBus;
        this.createKeyMapper = createKeyMapper;
        this.revokeKeyMapper = revokeKeyMapper;
    }

    public PublishableKeyResponse createPublishableKey(String channelIdStr, CreatePublishableKeyRequest request) {
        CreateSellerPublishableKeyCommand cmd = createKeyMapper.toCommand(channelIdStr, request);
        PublishableKeyOutboundResult result = commandBus.dispatch(cmd);
        return createKeyMapper.toResponse(result);
    }

    public void revokePublishableKey(String channelIdStr, String keyIdStr) {
        RevokeSellerPublishableKeyCommand cmd = revokeKeyMapper.toCommand(channelIdStr, keyIdStr);
        commandBus.dispatch(cmd);
    }
}
