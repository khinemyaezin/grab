package com.grab.service.authorizationserver.adapter.inbound.web;

import com.grab.service.authorizationserver.application.port.inbound.ResolveLiveIssuerSessionUseCase;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class LiveIssuerSessionFilter extends OncePerRequestFilter {
    private final ResolveLiveIssuerSessionUseCase liveSessionUseCase;

    public LiveIssuerSessionFilter(ResolveLiveIssuerSessionUseCase liveSessionUseCase) {
        this.liveSessionUseCase = liveSessionUseCase;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getServletPath();
        Authentication existing = SecurityContextHolder.getContext().getAuthentication();
        if ("/oauth2/authorize".equals(path) && existing != null && existing.isAuthenticated()) {
            String subject = existing.getName();
            long loginVersion = AccountFormAuthenticationProvider.loginVersion(existing);
            boolean isLive = liveSessionUseCase.isSessionLive(subject, loginVersion);
            if (!isLive) {
                SecurityContextLogoutHandler logout = new SecurityContextLogoutHandler();
                logout.logout(request, response, existing);
            }
        }
        chain.doFilter(request, response);
    }
}
