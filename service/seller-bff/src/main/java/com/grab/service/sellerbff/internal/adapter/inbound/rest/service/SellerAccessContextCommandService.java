package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerAuthResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.SellerSessionIdentityMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.command.model.SellerIdentityAdminCommands.SwitchAccessContextCommand;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.SellerAuthOutboundResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class SellerAccessContextCommandService {

    private final CommandBus commandBus;
    private final SellerSessionIdentityMapper mapper;

    public SellerAccessContextCommandService(
            @Qualifier("sellerCommandBus") CommandBus commandBus,
            SellerSessionIdentityMapper mapper
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus is required");
        this.mapper = Objects.requireNonNull(mapper, "mapper is required");
    }

    public SellerAuthResponse switchContext(String assignmentId, String currentRefreshToken, SellerSecurityPrincipal principal) {
        SellerAuthOutboundResult result = commandBus.dispatch(new SwitchAccessContextCommand(
                principal.getPlatformUserId(),
                assignmentId,
                currentRefreshToken
        ));
        return mapper.toSellerAuthResponse(result);
    }
}
