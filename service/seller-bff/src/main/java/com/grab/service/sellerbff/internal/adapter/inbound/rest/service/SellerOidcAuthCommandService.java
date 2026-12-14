package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc.SellerOidcTokenRevocationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.Objects;

@Service
public class SellerOidcAuthCommandService {

    private final SellerOidcAuthQueryService oidcAuthQueryService;
    private final SellerOidcTokenRevocationService tokenRevocationService;

    public SellerOidcAuthCommandService(
            SellerOidcAuthQueryService oidcAuthQueryService,
            SellerOidcTokenRevocationService tokenRevocationService
    ) {
        this.oidcAuthQueryService = Objects.requireNonNull(oidcAuthQueryService, "oidcAuthQueryService is required");
        this.tokenRevocationService = Objects.requireNonNull(
                tokenRevocationService,
                "tokenRevocationService is required"
        );
    }

    public URI logout(Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
        URI destination = oidcAuthQueryService.resolveLogoutUri(authentication);
        tokenRevocationService.revokeForSession(authentication, request, response);
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        return destination;
    }
}
