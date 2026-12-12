package com.grab.authorization.infrastructure.security;

import com.grab.framework.security.AuthenticatedActor;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class ActorAuthenticationToken extends AbstractAuthenticationToken {

    private final AuthenticatedActor actor;
    private final String bearerTokenValue;

    public ActorAuthenticationToken(AuthenticatedActor actor, String bearerTokenValue) {
        super(toGrantedAuthorities(actor));
        this.actor = Objects.requireNonNull(actor, "actor is required");
        this.bearerTokenValue = normalizeToken(bearerTokenValue);
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return bearerTokenValue;
    }

    @Override
    public AuthenticatedActor getPrincipal() {
        return actor;
    }

    @Override
    public String getName() {
        return actor.platformUserId();
    }

    public AuthenticatedActor actor() {
        return actor;
    }

    public Optional<String> bearerToken() {
        return Optional.ofNullable(bearerTokenValue);
    }

    private static Collection<? extends GrantedAuthority> toGrantedAuthorities(AuthenticatedActor actor) {
        Objects.requireNonNull(actor, "actor is required");
        Set<String> authorities = actor.authorities();
        return authorities.stream()
                .map(SimpleGrantedAuthority::new)
                .toList();
    }

    private static String normalizeToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        return token.trim();
    }
}
