package com.grab.authorization.infrastructure.security;

import com.grab.framework.security.AccessContext;
import com.grab.framework.security.AuthenticatedActor;
import com.grab.service.contract.http.account.scim.GrabOidcClaims;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtToActorAuthenticationConverterTest {

    private final JwtToActorAuthenticationConverter converter = new JwtToActorAuthenticationConverter();

    @Test
    void convertsFullClaimsIntoActorAuthenticationToken() {
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        Jwt jwt = Jwt.withTokenValue("raw.jwt.token")
                .header("alg", "RS256")
                .subject("sub-100")
                .issuer("http://localhost:9000")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(900))
                .claim(GrabOidcClaims.PLATFORM_USER_ID, "plat-user-1")
                .claim(GrabOidcClaims.EMAIL, "owner@merchant.test")
                .claim(GrabOidcClaims.ASSIGNMENT_ID, "assign-9")
                .claim(GrabOidcClaims.SCOPE_KEY, "merchant.account")
                .claim(GrabOidcClaims.SCOPE_ID, "mer-9")
                .claim(GrabOidcClaims.ROLE, "MERCHANT_OWNER")
                .claim(GrabOidcClaims.AUTHORITIES, List.of("INVENTORY_WRITE", "CATALOG_READ"))
                .claim(GrabOidcClaims.AUTHENTICATION_VERSION, 3L)
                .build();

        AbstractAuthenticationToken authentication = converter.convert(jwt);

        assertThat(authentication).isInstanceOf(ActorAuthenticationToken.class);
        ActorAuthenticationToken token = (ActorAuthenticationToken) authentication;
        assertThat(token.isAuthenticated()).isTrue();
        assertThat(token.bearerToken()).contains("raw.jwt.token");
        assertThat(token.getName()).isEqualTo("plat-user-1");

        AuthenticatedActor actor = token.actor();
        assertThat(actor.platformUserId()).isEqualTo("plat-user-1");
        assertThat(actor.issuer()).isEqualTo("http://localhost:9000");
        assertThat(actor.subject()).isEqualTo("sub-100");
        assertThat(actor.email()).isEqualTo("owner@merchant.test");
        assertThat(actor.roles()).containsExactly("MERCHANT_OWNER");
        assertThat(actor.authorities()).containsExactlyInAnyOrder("INVENTORY_WRITE", "CATALOG_READ");
        assertThat(actor.authenticationVersion()).isEqualTo(3L);
        assertThat(actor.accessContext()).isEqualTo(new AccessContext("assign-9", "merchant.account", "mer-9"));

        List<String> grantedAuthorities = token.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        assertThat(grantedAuthorities).containsExactlyInAnyOrder("INVENTORY_WRITE", "CATALOG_READ");
    }

    @Test
    void leavesAccessContextNullForOnboardingJwt() {
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        Jwt jwt = Jwt.withTokenValue("onboarding.jwt")
                .header("alg", "RS256")
                .subject("sub-200")
                .issuer("http://localhost:9000")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(900))
                .claim(GrabOidcClaims.ONBOARDING_SCOPE, "true")
                .claim(GrabOidcClaims.PLATFORM_USER_ID, "plat-user-2")
                .claim(GrabOidcClaims.EMAIL, "new@merchant.test")
                .build();

        ActorAuthenticationToken token = (ActorAuthenticationToken) converter.convert(jwt);

        assertThat(token.actor().accessContext()).isNull();
        assertThat(token.actor().roles()).isEmpty();
        assertThat(token.actor().authorities()).isEmpty();
        assertThat(token.actor().authenticationVersion()).isZero();
    }

    @Test
    void rejectsJwtMissingBothSubjectAndPlatformUserId() {
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        Jwt jwt = new Jwt(
                "missing-sub.jwt",
                now,
                now.plusSeconds(900),
                Map.of("alg", "RS256"),
                Map.of("email", "nobody@merchant.test")
        );

        assertThatThrownBy(() -> converter.convert(jwt))
                .isInstanceOf(BadCredentialsException.class);
    }
}
