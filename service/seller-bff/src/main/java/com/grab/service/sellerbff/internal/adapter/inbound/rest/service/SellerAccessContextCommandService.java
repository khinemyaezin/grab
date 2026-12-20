package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerAuthResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.SwitchAccessContextMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc.PendingContextSwitchStore;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.command.model.SellerIdentityAdminCommands.SwitchAccessContextCommand;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.SellerAuthOutboundResult;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class SellerAccessContextCommandService {

    private final CommandBus commandBus;
    private final SwitchAccessContextMapper mapper;
    private final PendingContextSwitchStore pendingContextSwitchStore;

    public SellerAccessContextCommandService(
            @Qualifier("sellerCommandBus") CommandBus commandBus,
            SwitchAccessContextMapper mapper,
            PendingContextSwitchStore pendingContextSwitchStore
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus is required");
        this.mapper = Objects.requireNonNull(mapper, "mapper is required");
        this.pendingContextSwitchStore = Objects.requireNonNull(
                pendingContextSwitchStore,
                "pendingContextSwitchStore is required"
        );
    }

    public SellerAuthResponse switchContext(String assignmentId, String currentRefreshToken, SellerSecurityPrincipal principal) {
        SellerAuthOutboundResult result = commandBus.dispatch(new SwitchAccessContextCommand(
                principal.getPlatformUserId(),
                assignmentId,
                currentRefreshToken
        ));
        return mapper.toResponse(result);
    }

    public void clearPendingContextSelection(HttpServletRequest request) {
        pendingContextSwitchStore.clear(request);
    }

    public void storePendingContextSelection(HttpServletRequest request, String assignmentId) {
        pendingContextSwitchStore.store(request, assignmentId);
    }
}
