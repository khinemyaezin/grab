package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerLogoutResponse;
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

    private final SellerOidcTokenRevocationService tokenRevocationService;

    public SellerOidcAuthCommandService(SellerOidcTokenRevocationService tokenRevocationService) {
        this.tokenRevocationService = Objects.requireNonNull(
                tokenRevocationService,
                "tokenRevocationService is required"
        );
    }

    public SellerLogoutResponse logout(
            Authentication authentication,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        URI destination = tokenRevocationService.resolveLogoutDestination(authentication);
        tokenRevocationService.revokeForSession(authentication, request, response);
        SecurityContextLogoutHandler logoutHandler = new SecurityContextLogoutHandler();
        logoutHandler.logout(request, response, authentication);
        return new SellerLogoutResponse(destination.toString());
    }
}
