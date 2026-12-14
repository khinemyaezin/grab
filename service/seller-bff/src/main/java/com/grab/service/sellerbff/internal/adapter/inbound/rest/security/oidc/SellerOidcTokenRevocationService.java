package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.service.sellerbff.internal.command.model.SellerOidcCommands.RevokeOidcSessionTokensCommand;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.stereotype.Service;

import java.util.Map;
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
            String revocationEndpoint = resolveDiscoveredRevocationEndpoint();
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

    private String resolveDiscoveredRevocationEndpoint() {
        if (clientRegistrationRepository == null) {
            return null;
        }
        ClientRegistration registration = clientRegistrationRepository.findByRegistrationId(
                SellerOidcRoutes.REGISTRATION_ID
        );
        if (registration == null) {
            return null;
        }
        ClientRegistration.ProviderDetails providerDetails = registration.getProviderDetails();
        Map<String, Object> metadata = providerDetails.getConfigurationMetadata();
        if (metadata == null) {
            return null;
        }
        Object endpoint = metadata.get("revocation_endpoint");
        if (endpoint == null) {
            return null;
        }
        String endpointValue = endpoint.toString().trim();
        return endpointValue.isBlank() ? null : endpointValue;
    }
}
