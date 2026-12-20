package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

import java.util.Map;

public final class SellerOidcDiscoveryMetadata {

    private SellerOidcDiscoveryMetadata() {
    }

    public static String resolveEndpoint(ClientRegistrationRepository repository, String metadataKey) {
        if (repository == null || metadataKey == null || metadataKey.isBlank()) {
            return null;
        }
        ClientRegistration registration = repository.findByRegistrationId(SellerOidcRoutes.REGISTRATION_ID);
        if (registration == null) {
            return null;
        }
        ClientRegistration.ProviderDetails providerDetails = registration.getProviderDetails();
        Map<String, Object> metadata = providerDetails.getConfigurationMetadata();
        if (metadata == null) {
            return null;
        }
        Object endpoint = metadata.get(metadataKey);
        if (endpoint == null) {
            return null;
        }
        String value = endpoint.toString().trim();
        return value.isBlank() ? null : value;
    }
}
