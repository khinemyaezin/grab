package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import java.net.URI;

public final class SellerOidcRoutes {
    public static final String REGISTRATION_ID = "seller";
    public static final String AUTHORIZATION_BASE = "/oauth2/authorization";
    public static final String LOGIN = AUTHORIZATION_BASE + "/" + REGISTRATION_ID;
    public static final String CALLBACK = "/login/oauth2/code/" + REGISTRATION_ID;
    public static final String PROMPT_SELECT_CONTEXT = "select_context";
    public static final String PARAM_ASSIGNMENT_ID = "assignment_id";
    public static final URI SELECT_CONTEXT_URI = URI.create(LOGIN + "?prompt=" + PROMPT_SELECT_CONTEXT);

    private SellerOidcRoutes() {}
}
