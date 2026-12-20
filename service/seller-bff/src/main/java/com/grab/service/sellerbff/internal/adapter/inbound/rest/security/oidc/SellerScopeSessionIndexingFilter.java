package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Objects;

final class SellerScopeSessionIndexingFilter extends OncePerRequestFilter {

    private final SellerScopeSessionIndexer scopeSessionIndexer;

    SellerScopeSessionIndexingFilter(SellerScopeSessionIndexer scopeSessionIndexer) {
        this.scopeSessionIndexer = Objects.requireNonNull(scopeSessionIndexer, "scopeSessionIndexer is required");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        SecurityContext securityContext = SecurityContextHolder.getContext();
        Authentication authentication = securityContext == null ? null : securityContext.getAuthentication();
        HttpSession session = request.getSession(false);
        scopeSessionIndexer.indexIfPresent(session, authentication);
        filterChain.doFilter(request, response);
    }
}
