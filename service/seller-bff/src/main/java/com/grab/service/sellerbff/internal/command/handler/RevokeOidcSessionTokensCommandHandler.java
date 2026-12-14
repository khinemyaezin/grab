package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerOidcCommands.RevokeOidcSessionTokensCommand;
import com.grab.service.sellerbff.port.outbound.SellerOidcProviderOutboundPort;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class RevokeOidcSessionTokensCommandHandler implements CommandHandler<RevokeOidcSessionTokensCommand, Void> {

    private final SellerOidcProviderOutboundPort oidcProviderOutboundPort;

    public RevokeOidcSessionTokensCommandHandler(SellerOidcProviderOutboundPort oidcProviderOutboundPort) {
        this.oidcProviderOutboundPort = Objects.requireNonNull(
                oidcProviderOutboundPort,
                "oidcProviderOutboundPort is required"
        );
    }

    @Override
    public Void handle(RevokeOidcSessionTokensCommand command) {
        oidcProviderOutboundPort.revokeTokens(
                command.discoveredRevocationEndpoint(),
                command.refreshToken(),
                command.accessToken()
        );
        return null;
    }

    @Override
    public Class<RevokeOidcSessionTokensCommand> getCommandType() {
        return RevokeOidcSessionTokensCommand.class;
    }
}
