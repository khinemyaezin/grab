package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerOidcQueries.GetOidcRegisterUriQuery;
import com.grab.service.sellerbff.port.outbound.SellerOidcProviderOutboundPort;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Objects;

@Component
public class GetOidcRegisterUriQueryHandler implements QueryHandler<GetOidcRegisterUriQuery, URI> {

    private final SellerOidcProviderOutboundPort oidcProviderOutboundPort;

    public GetOidcRegisterUriQueryHandler(SellerOidcProviderOutboundPort oidcProviderOutboundPort) {
        this.oidcProviderOutboundPort = Objects.requireNonNull(
                oidcProviderOutboundPort,
                "oidcProviderOutboundPort is required"
        );
    }

    @Override
    public URI handle(GetOidcRegisterUriQuery query) {
        return oidcProviderOutboundPort.registerUri();
    }

    @Override
    public Class<GetOidcRegisterUriQuery> getQueryType() {
        return GetOidcRegisterUriQuery.class;
    }
}
