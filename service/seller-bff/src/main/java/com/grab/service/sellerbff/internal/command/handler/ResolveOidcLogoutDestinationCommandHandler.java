package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerOidcCommands.ResolveOidcLogoutDestinationCommand;
import com.grab.service.sellerbff.port.outbound.SellerOidcProviderOutboundPort;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Objects;

@Component
public class ResolveOidcLogoutDestinationCommandHandler
        implements CommandHandler<ResolveOidcLogoutDestinationCommand, URI> {

    private final SellerOidcProviderOutboundPort oidcProviderOutboundPort;

    public ResolveOidcLogoutDestinationCommandHandler(SellerOidcProviderOutboundPort oidcProviderOutboundPort) {
        this.oidcProviderOutboundPort = Objects.requireNonNull(
                oidcProviderOutboundPort,
                "oidcProviderOutboundPort is required"
        );
    }

    @Override
    public URI handle(ResolveOidcLogoutDestinationCommand command) {
        return oidcProviderOutboundPort.logoutDestination(
                command.idTokenHint(),
                command.discoveredLogoutEndpoint()
        );
    }

    @Override
    public Class<ResolveOidcLogoutDestinationCommand> getCommandType() {
        return ResolveOidcLogoutDestinationCommand.class;
    }
}
