package com.grab.service.sellerbff.internal.query.model;

import com.grab.framework.cqrs.query.Query;

import java.net.URI;

public final class SellerOidcQueries {

    private SellerOidcQueries() {}

    public record GetOidcRegisterUriQuery() implements Query<URI> {}

    public record ResolveOidcLogoutUriQuery(
            String idTokenHint,
            String discoveredLogoutEndpoint
    ) implements Query<URI> {}
}
