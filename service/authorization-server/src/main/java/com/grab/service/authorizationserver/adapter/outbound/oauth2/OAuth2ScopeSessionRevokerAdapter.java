package com.grab.service.authorizationserver.adapter.outbound.oauth2;

import com.grab.service.authorizationserver.application.port.outbound.ScopeSessionRevokerPort;
import com.grab.service.authorizationserver.core.grant.AuthorizationTokenSupport;
import com.grab.service.authorizationserver.core.user.SelectedContext;
import com.grab.service.authorizationserver.port.outbound.GrantFamilyStorePort;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

@Component
public class OAuth2ScopeSessionRevokerAdapter implements ScopeSessionRevokerPort {

    private final GrantFamilyStorePort grantFamilies;
    private final OAuth2AuthorizationService authorizations;

    public OAuth2ScopeSessionRevokerAdapter(
            GrantFamilyStorePort grantFamilies,
            OAuth2AuthorizationService authorizations
    ) {
        this.grantFamilies = Objects.requireNonNull(grantFamilies, "grantFamilies is required");
        this.authorizations = Objects.requireNonNull(authorizations, "authorizations is required");
    }

    @Override
    public void revokeByUserAndScope(String iamUserId, String scopeKey, String scopeId) {
        List<String> authorizationIds = grantFamilies.findAuthorizationIdsByPrincipalName(iamUserId);
        for (String authorizationId : authorizationIds) {
            grantFamilies.inTransaction(() -> {
                if (!grantFamilies.lock(authorizationId)) {
                    return null;
                }
                OAuth2Authorization found = authorizations.findById(authorizationId);
                if (found == null) {
                    return null;
                }
                SelectedContext context = SelectedContext.from(found);
                if (context != null
                        && Objects.equals(scopeKey, context.scopeKey())
                        && Objects.equals(scopeId, context.scopeId())) {
                    AuthorizationTokenSupport.invalidate(authorizations, found);
                }
                return null;
            });
        }
    }
}
