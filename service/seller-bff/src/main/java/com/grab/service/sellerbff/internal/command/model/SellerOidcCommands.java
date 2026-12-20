package com.grab.service.sellerbff.internal.command.model;

import com.grab.framework.cqrs.command.Command;

import java.net.URI;

public final class SellerOidcCommands {

    private SellerOidcCommands() {}

    public record RevokeOidcSessionTokensCommand(
            String discoveredRevocationEndpoint,
            String refreshToken,
            String accessToken
    ) implements Command<Void> {}

    public record ResolveOidcLogoutDestinationCommand(
            String idTokenHint,
            String discoveredLogoutEndpoint
    ) implements Command<URI> {}
}
