package com.grab.service.authorizationserver.core.logout;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.endpoint.OidcParameterNames;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.oidc.authentication.OidcLogoutAuthenticationToken;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ActiveClientLogoutProviderTest {

    @Test
    void invalidatesAuthorizationGrantTokensAfterSuccessfulOidcLogout() {
        AuthenticationProvider delegate = mock(AuthenticationProvider.class);
        OAuth2AuthorizationService authorizations = mock(OAuth2AuthorizationService.class);
        RegisteredClientRepository clients = mock(RegisteredClientRepository.class);
        ActiveClientLogoutProvider provider = new ActiveClientLogoutProvider(delegate, authorizations, clients);

        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        Instant expiresAt = now.plusSeconds(600);
        RegisteredClient registeredClient = RegisteredClient.withId("reg-1")
                .clientId("seller")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://localhost:8080/login/oauth2/code/seller")
                .build();
        OidcIdToken idToken = new OidcIdToken("id-tok", now, expiresAt, Map.of("sub", "user-1"));
        OAuth2AccessToken accessToken = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, "acc-tok", now, expiresAt);
        OAuth2RefreshToken refreshToken = new OAuth2RefreshToken("ref-tok", now, expiresAt);
        OAuth2Authorization authorization = OAuth2Authorization.withRegisteredClient(registeredClient)
                .id("auth-1")
                .principalName("user-1")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .token(idToken)
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .build();

        TestingAuthenticationToken principal = new TestingAuthenticationToken("user-1", "n/a");
        OidcLogoutAuthenticationToken token = new OidcLogoutAuthenticationToken(
                "id-tok", principal, "sess-1", "seller", "http://localhost:5173", "state-1"
        );
        OAuth2TokenType idTokenType = new OAuth2TokenType(OidcParameterNames.ID_TOKEN);
        when(authorizations.findByToken("id-tok", idTokenType)).thenReturn(authorization);
        when(clients.findById("reg-1")).thenReturn(registeredClient);
        when(delegate.authenticate(token)).thenReturn(token);

        Authentication result = provider.authenticate(token);

        assertThat(result).isSameAs(token);
        verify(authorizations).save(any(OAuth2Authorization.class));
    }

    @Test
    void rejectsUnknownIdTokenHint() {
        AuthenticationProvider delegate = mock(AuthenticationProvider.class);
        OAuth2AuthorizationService authorizations = mock(OAuth2AuthorizationService.class);
        RegisteredClientRepository clients = mock(RegisteredClientRepository.class);
        ActiveClientLogoutProvider provider = new ActiveClientLogoutProvider(delegate, authorizations, clients);

        TestingAuthenticationToken principal = new TestingAuthenticationToken("user-1", "n/a");
        OidcLogoutAuthenticationToken token = new OidcLogoutAuthenticationToken(
                "missing-tok", principal, "sess-1", "seller", "http://localhost:5173", "state-1"
        );
        OAuth2TokenType idTokenType = new OAuth2TokenType(OidcParameterNames.ID_TOKEN);
        when(authorizations.findByToken("missing-tok", idTokenType)).thenReturn(null);

        assertThatThrownBy(() -> provider.authenticate(token))
                .isInstanceOf(OAuth2AuthenticationException.class);
    }
}
