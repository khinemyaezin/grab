package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.service.sellerbff.internal.command.model.SellerOidcCommands.ResolveOidcLogoutDestinationCommand;
import com.grab.service.sellerbff.internal.command.model.SellerOidcCommands.RevokeOidcSessionTokensCommand;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.Objects;

@Service
public class SellerOidcTokenRevocationService {

    private final OAuth2AuthorizedClientRepository authorizedClientRepository;
    private final ClientRegistrationRepository clientRegistrationRepository;
    private final CommandBus commandBus;

    public SellerOidcTokenRevocationService(
            OAuth2AuthorizedClientRepository authorizedClientRepository,
            ObjectProvider<ClientRegistrationRepository> clientRegistrationRepositoryProvider,
            @Qualifier("sellerCommandBus") CommandBus commandBus
    ) {
        this.authorizedClientRepository = Objects.requireNonNull(
                authorizedClientRepository,
                "authorizedClientRepository is required"
        );
        this.clientRegistrationRepository = clientRegistrationRepositoryProvider.getIfAvailable();
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus is required");
    }

    public URI resolveLogoutDestination(Authentication authentication) {
        String idTokenHint = extractIdToken(authentication);
        String discoveredEndSessionEndpoint = SellerOidcDiscoveryMetadata.resolveEndpoint(
                clientRegistrationRepository,
                "end_session_endpoint"
        );
        ResolveOidcLogoutDestinationCommand command = new ResolveOidcLogoutDestinationCommand(
                idTokenHint,
                discoveredEndSessionEndpoint
        );
        return commandBus.dispatch(command);
    }

    public void revokeForSession(
            Authentication authentication,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        if (authentication == null) {
            return;
        }
        OAuth2AuthorizedClient authorizedClient = authorizedClientRepository.loadAuthorizedClient(
                SellerOidcRoutes.REGISTRATION_ID,
                authentication,
                request
        );
        if (authorizedClient == null) {
            return;
        }
        try {
            OAuth2RefreshToken refreshToken = authorizedClient.getRefreshToken();
            OAuth2AccessToken accessToken = authorizedClient.getAccessToken();
            String refreshTokenValue = refreshToken == null ? null : refreshToken.getTokenValue();
            String accessTokenValue = accessToken == null ? null : accessToken.getTokenValue();
            String revocationEndpoint = SellerOidcDiscoveryMetadata.resolveEndpoint(
                    clientRegistrationRepository,
                    "revocation_endpoint"
            );
            commandBus.dispatch(new RevokeOidcSessionTokensCommand(
                    revocationEndpoint,
                    refreshTokenValue,
                    accessTokenValue
            ));
        } finally {
            authorizedClientRepository.removeAuthorizedClient(
                    SellerOidcRoutes.REGISTRATION_ID,
                    authentication,
                    request,
                    response
            );
        }
    }

    private static String extractIdToken(Authentication authentication) {
        if (authentication != null
                && authentication.getPrincipal() instanceof OidcUser oidcUser
                && oidcUser.getIdToken() != null) {
            return oidcUser.getIdToken().getTokenValue();
        }
        return null;
    }
}
