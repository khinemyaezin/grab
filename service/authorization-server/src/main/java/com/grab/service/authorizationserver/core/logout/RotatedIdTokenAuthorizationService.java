package com.grab.service.authorizationserver.core.logout;

import com.grab.service.authorizationserver.port.outbound.GrantFamilyStorePort;
import org.springframework.security.oauth2.core.oidc.endpoint.OidcParameterNames;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;

public class RotatedIdTokenAuthorizationService implements OAuth2AuthorizationService {
    private static final OAuth2TokenType ID_TOKEN = new OAuth2TokenType(OidcParameterNames.ID_TOKEN);

    private final OAuth2AuthorizationService delegate;
    private final GrantFamilyStorePort grantFamilies;

    public RotatedIdTokenAuthorizationService(OAuth2AuthorizationService delegate,
                                              GrantFamilyStorePort grantFamilies) {
        this.delegate = delegate;
        this.grantFamilies = grantFamilies;
    }

    @Override
    public void save(OAuth2Authorization authorization) {
        delegate.save(authorization);
    }

    @Override
    public void remove(OAuth2Authorization authorization) {
        delegate.remove(authorization);
    }

    @Override
    public OAuth2Authorization findById(String id) {
        return delegate.findById(id);
    }

    @Override
    public OAuth2Authorization findByToken(String token, OAuth2TokenType tokenType) {
        OAuth2Authorization found = delegate.findByToken(token, tokenType);
        if (found != null || !ID_TOKEN.equals(tokenType) || token == null || token.isBlank()) {
            return found;
        }
        String authorizationId = grantFamilies.findAuthorizationIdByRotatedIdToken(token);
        return authorizationId == null ? null : delegate.findById(authorizationId);
    }
}
