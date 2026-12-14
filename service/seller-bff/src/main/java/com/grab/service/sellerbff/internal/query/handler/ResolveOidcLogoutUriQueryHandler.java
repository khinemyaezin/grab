package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerOidcQueries.ResolveOidcLogoutUriQuery;
import com.grab.service.sellerbff.port.outbound.SellerOidcProviderOutboundPort;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Objects;

@Component
public class ResolveOidcLogoutUriQueryHandler implements QueryHandler<ResolveOidcLogoutUriQuery, URI> {

    private final SellerOidcProviderOutboundPort oidcProviderOutboundPort;

    public ResolveOidcLogoutUriQueryHandler(SellerOidcProviderOutboundPort oidcProviderOutboundPort) {
        this.oidcProviderOutboundPort = Objects.requireNonNull(
                oidcProviderOutboundPort,
                "oidcProviderOutboundPort is required"
        );
    }

    @Override
    public URI handle(ResolveOidcLogoutUriQuery query) {
        return oidcProviderOutboundPort.logoutDestination(
                query.idTokenHint(),
                query.discoveredLogoutEndpoint()
        );
    }

    @Override
    public Class<ResolveOidcLogoutUriQuery> getQueryType() {
        return ResolveOidcLogoutUriQuery.class;
    }
}
