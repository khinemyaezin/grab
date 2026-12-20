package com.grab.service.sellerbff.port.outbound;

import java.net.URI;

/**
 * Outbound port for external OIDC identity provider interactions outside seller-bff.
 */
public interface SellerOidcProviderOutboundPort {

    URI registerUri();

    URI logoutDestination(String idTokenHint, String discoveredLogoutEndpoint);

    void revokeTokens(String discoveredRevocationEndpoint, String refreshToken, String accessToken);

    void revokeScopeUserAuthorizations(String platformUserId, String scopeKey, String scopeId);
}
