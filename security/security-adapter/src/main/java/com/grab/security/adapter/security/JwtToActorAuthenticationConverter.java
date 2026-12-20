package com.grab.security.adapter.security;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.security.core.claim.GrabOidcClaims;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jwt.Jwt;

import java.net.URL;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public final class JwtToActorAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private static final Logger log = Loggers.getLogger(JwtToActorAuthenticationConverter.class);
    private static final String DEFAULT_ISSUER = "grab-iam";

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Objects.requireNonNull(jwt, "jwt is required");
        String rawSubject = jwt.getSubject();
        String rawPlatformUserId = jwt.getClaimAsString(GrabOidcClaims.PLATFORM_USER_ID);
        String subject = firstNonBlank(rawSubject, rawPlatformUserId);
        if (subject == null) {
            throw new BadCredentialsException("JWT subject or platform_user_id claim is required");
        }
        String platformUserId = firstNonBlank(rawPlatformUserId, subject);
        String issuer = resolveIssuer(jwt);
        String rawEmail = jwt.getClaimAsString(GrabOidcClaims.EMAIL);
        String trimmedEmail = trimToNull(rawEmail);
        String email = trimmedEmail != null ? trimmedEmail : "";
        Set<String> roles = extractRoles(jwt);
        Set<String> authorities = extractAuthorities(jwt);
        AccessContext accessContext = extractAccessContext(jwt);
        long authenticationVersion = extractVersion(jwt);

        AuthenticatedActor actor = new AuthenticatedActor(
                platformUserId,
                issuer,
                subject,
                email,
                roles,
                authorities,
                accessContext,
                authenticationVersion
        );
        String tokenValue = jwt.getTokenValue();
        return new ActorAuthenticationToken(actor, tokenValue);
    }

    private static String resolveIssuer(Jwt jwt) {
        URL issuerUrl = jwt.getIssuer();
        if (issuerUrl != null) {
            return issuerUrl.toString();
        }
        String claimIssuer = jwt.getClaimAsString("iss");
        return firstNonBlank(claimIssuer, DEFAULT_ISSUER);
    }

    private static Set<String> extractRoles(Jwt jwt) {
        Object claimValue = jwt.getClaim(GrabOidcClaims.ROLE);
        if (claimValue == null) {
            return Set.of();
        }
        if (claimValue instanceof Collection<?> rawRoles) {
            return collectNonBlankStrings(rawRoles);
        }
        String roleText = trimToNull(claimValue.toString());
        if (roleText == null) {
            return Set.of();
        }
        return Set.of(roleText);
    }

    private static Set<String> extractAuthorities(Jwt jwt) {
        Object claimValue = jwt.getClaim(GrabOidcClaims.AUTHORITIES);
        if (!(claimValue instanceof Collection<?> rawAuthorities)) {
            return Set.of();
        }
        return collectNonBlankStrings(rawAuthorities);
    }

    private static Set<String> collectNonBlankStrings(Collection<?> items) {
        Set<String> resolved = new HashSet<>();
        for (Object item : items) {
            if (item == null) {
                continue;
            }
            String rawText = item.toString();
            String text = trimToNull(rawText);
            if (text != null) {
                resolved.add(text);
            }
        }
        return Set.copyOf(resolved);
    }

    private static AccessContext extractAccessContext(Jwt jwt) {
        String rawAssignmentId = jwt.getClaimAsString(GrabOidcClaims.ASSIGNMENT_ID);
        String rawScopeKey = jwt.getClaimAsString(GrabOidcClaims.SCOPE_KEY);
        String rawScopeId = jwt.getClaimAsString(GrabOidcClaims.SCOPE_ID);
        String assignmentId = trimToNull(rawAssignmentId);
        String scopeKey = trimToNull(rawScopeKey);
        String scopeId = trimToNull(rawScopeId);
        if (scopeKey == null && scopeId == null) {
            return null;
        }
        if (scopeKey == null || scopeId == null) {
            log.warn("Ignoring partial access context claims in JWT: scopeKeyPresent={}, scopeIdPresent={}",
                    scopeKey != null, scopeId != null);
            return null;
        }
        return new AccessContext(assignmentId, scopeKey, scopeId);
    }

    private static long extractVersion(Jwt jwt) {
        Object rawVersion = jwt.getClaim(GrabOidcClaims.AUTHENTICATION_VERSION);
        if (rawVersion instanceof Number number) {
            long value = number.longValue();
            return Math.max(0L, value);
        }
        if (rawVersion instanceof String text && !text.isBlank()) {
            try {
                String trimmed = text.trim();
                long value = Long.parseLong(trimmed);
                return Math.max(0L, value);
            } catch (NumberFormatException exception) {
                log.warn("Ignoring non-numeric authentication_version claim value={}", text);
                return 0L;
            }
        }
        return 0L;
    }

    private static String firstNonBlank(String primary, String fallback) {
        String first = trimToNull(primary);
        if (first != null) {
            return first;
        }
        return trimToNull(fallback);
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
