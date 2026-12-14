package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc.SellerOidcRoutes;
import com.grab.service.sellerbff.internal.query.model.SellerOidcQueries.GetOidcRegisterUriQuery;
import com.grab.service.sellerbff.internal.query.model.SellerOidcQueries.ResolveOidcLogoutUriQuery;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.Map;
import java.util.Objects;

@Service
public class SellerOidcAuthQueryService {

    private final QueryBus queryBus;
    private final ClientRegistrationRepository clientRegistrationRepository;

    public SellerOidcAuthQueryService(
            @Qualifier("sellerQueryBus") QueryBus queryBus,
            ObjectProvider<ClientRegistrationRepository> clientRegistrationRepositoryProvider
    ) {
        this.queryBus = Objects.requireNonNull(queryBus, "queryBus is required");
        this.clientRegistrationRepository = clientRegistrationRepositoryProvider.getIfAvailable();
    }

    public URI getRegisterUri() {
        return queryBus.dispatch(new GetOidcRegisterUriQuery());
    }

    public URI resolveLogoutUri(Authentication authentication) {
        String idTokenHint = extractIdToken(authentication);
        String discoveredEndSessionEndpoint = resolveDiscoveredEndSessionEndpoint();
        return queryBus.dispatch(new ResolveOidcLogoutUriQuery(idTokenHint, discoveredEndSessionEndpoint));
    }

    private String resolveDiscoveredEndSessionEndpoint() {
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
        Object endpoint = metadata.get("end_session_endpoint");
        if (endpoint == null) {
            return null;
        }
        String endpointValue = endpoint.toString().trim();
        return endpointValue.isBlank() ? null : endpointValue;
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
