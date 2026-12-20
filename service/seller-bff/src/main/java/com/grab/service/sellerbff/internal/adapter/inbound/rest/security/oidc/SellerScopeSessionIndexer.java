package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import com.grab.security.core.AccessContext;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.port.outbound.SellerSessionRevocationOutboundPort;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
final class SellerScopeSessionIndexer {

    static final String INDEXED_SCOPE_KEY_ATTRIBUTE = "indexedScopeKey";

    private final ObjectProvider<SellerSessionRevocationOutboundPort> sessionRevocationProvider;

    SellerScopeSessionIndexer(ObjectProvider<SellerSessionRevocationOutboundPort> sessionRevocationProvider) {
        this.sessionRevocationProvider = Objects.requireNonNull(
                sessionRevocationProvider,
                "sessionRevocationProvider is required"
        );
    }

    void indexIfPresent(HttpSession session, Authentication authentication) {
        SellerSessionRevocationOutboundPort revocationPort = sessionRevocationProvider.getIfAvailable();
        if (revocationPort == null || session == null || authentication == null) {
            return;
        }
        if (!(authentication.getPrincipal() instanceof SellerSecurityPrincipal principal)) {
            return;
        }
        AccessContext context = principal.getAccessContext().orElse(null);
        if (context == null) {
            return;
        }
        String indexKey = context.scopeKey() + ":" + context.scopeId() + ":" + principal.getPlatformUserId();
        Object recorded = session.getAttribute(INDEXED_SCOPE_KEY_ATTRIBUTE);
        if (indexKey.equals(recorded)) {
            return;
        }
        revocationPort.recordScopeSession(
                context.scopeKey(),
                context.scopeId(),
                principal.getPlatformUserId(),
                session.getId()
        );
        session.setAttribute(INDEXED_SCOPE_KEY_ATTRIBUTE, indexKey);
    }
}
