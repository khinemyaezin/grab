package com.grab.service.sellerbff.internal.command.model;

import com.grab.framework.cqrs.command.Command;

public final class SellerOidcCommands {

    private SellerOidcCommands() {}

    public record RevokeOidcSessionTokensCommand(
            String discoveredRevocationEndpoint,
            String refreshToken,
            String accessToken
    ) implements Command<Void> {}
}
