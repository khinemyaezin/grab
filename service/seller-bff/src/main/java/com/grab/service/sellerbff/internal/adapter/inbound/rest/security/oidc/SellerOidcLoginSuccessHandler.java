package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Objects;

@Component
final class SellerOidcLoginSuccessHandler implements AuthenticationSuccessHandler {

    private final SellerOidcProperties properties;
    private final SellerScopeSessionIndexer scopeSessionIndexer;

    SellerOidcLoginSuccessHandler(
            SellerOidcProperties properties,
            SellerScopeSessionIndexer scopeSessionIndexer
    ) {
        this.properties = Objects.requireNonNull(properties, "properties is required");
        this.scopeSessionIndexer = Objects.requireNonNull(scopeSessionIndexer, "scopeSessionIndexer is required");
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException {
        HttpSession session = request.getSession(false);
        scopeSessionIndexer.indexIfPresent(session, authentication);
        String redirectUri = properties.ui().toASCIIString();
        response.sendRedirect(redirectUri);
    }
}
