package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.StartMerchantApplicationRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.StartSellerMerchantApplicationMapper;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.StartSellerMerchantApplicationCommand;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantOutboundResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class SellerBusinessMerchantApplicationCommandService {

    private static final String BUSINESS_MERCHANT_TYPE = "THIRD_PARTY";

    private final CommandBus commandBus;
    private final StartSellerMerchantApplicationMapper mapper;

    public SellerBusinessMerchantApplicationCommandService(
            @Qualifier("sellerCommandBus") CommandBus commandBus,
            StartSellerMerchantApplicationMapper mapper
    ) {
        this.commandBus = commandBus;
        this.mapper = mapper;
    }

    public MerchantResponse startBusinessApplication(String applicantUserId, StartMerchantApplicationRequest request) {
        StartSellerMerchantApplicationCommand command = new StartSellerMerchantApplicationCommand(
                applicantUserId,
                BUSINESS_MERCHANT_TYPE,
                request.displayName(),
                request.primaryMarketCountryCode()
        );
        MerchantOutboundResult result = commandBus.dispatch(command);
        return mapper.toResponse(result);
    }
}
