package com.grab.security.adapter.security;

import com.grab.security.core.AuthenticatedActor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

public final class SecurityContextActorResolver {

    private SecurityContextActorResolver() {
    }

    public static Optional<AuthenticatedActor> currentAuthenticatedActor() {
        SecurityContext context = SecurityContextHolder.getContext();
        if (context == null) {
            return Optional.empty();
        }
        Authentication authentication = context.getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        return extractActor(authentication);
    }

    public static Optional<AuthenticatedActor> currentActorIncludingUnauthenticated() {
        SecurityContext context = SecurityContextHolder.getContext();
        if (context == null) {
            return Optional.empty();
        }
        Authentication authentication = context.getAuthentication();
        if (authentication == null) {
            return Optional.empty();
        }
        return extractActor(authentication);
    }

    private static Optional<AuthenticatedActor> extractActor(Authentication authentication) {
        if (authentication instanceof ActorAuthenticationToken actorToken) {
            AuthenticatedActor actor = actorToken.actor();
            return Optional.of(actor);
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof AuthenticatedActor actor) {
            return Optional.of(actor);
        }
        return Optional.empty();
    }
}
