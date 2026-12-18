package com.grab.service.authorizationserver.core.grant;

import com.grab.service.authorizationserver.config.AuthorizationClientPolicies;
import com.grab.service.authorizationserver.config.AuthorizationClientProperties;
import com.grab.service.authorizationserver.config.AuthorizationClientProperties.Client;
import com.grab.service.authorizationserver.port.outbound.GrantFamilyStorePort;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2RefreshTokenAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthorizationRefreshTokenProviderTest {

    private AuthenticationProvider delegate;
    private OAuth2AuthorizationService authorizations;
    private GrantFamilyStorePort store;
    private AuthorizationIdentity identities;
    private AuthorizationClientPolicies policies;
    private AuthorizationRefreshTokenProvider provider;
    private RegisteredClient registeredClient;
    private OAuth2ClientAuthenticationToken clientAuth;

    @BeforeEach
    void setUp() {
        delegate = mock(AuthenticationProvider.class);
        authorizations = mock(OAuth2AuthorizationService.class);
        store = mock(GrantFamilyStorePort.class);
        identities = mock(AuthorizationIdentity.class);

        when(store.inTransaction(any())).thenAnswer(invocation -> {
            Supplier<?> supplier = invocation.getArgument(0);
            return supplier.get();
        });

        String hash = "{bcrypt}" + new BCryptPasswordEncoder(4).encode("secret");
        Client client = new Client(
                "seller-bff",
                "Seller BFF",
                hash,
                List.of("http://localhost:8080/login/oauth2/code/seller"),
                List.of("http://localhost:3000/"),
                List.of("openid", "profile", "email"),
                "grab-seller-api",
                null,
                null,
                null
        );
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("dev");
        policies = new AuthorizationClientPolicies(new AuthorizationClientProperties(List.of(client)), environment);

        provider = new AuthorizationRefreshTokenProvider(
                delegate, authorizations, store, identities, policies, new SimpleMeterRegistry());

        registeredClient = RegisteredClient.withId("reg-1")
                .clientId("seller-bff")
                .clientSecret(hash)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                .redirectUri("http://localhost:8080/login/oauth2/code/seller")
                .scope("openid")
                .scope("profile")
                .scope("email")
                .build();
        clientAuth = new OAuth2ClientAuthenticationToken(
                registeredClient, ClientAuthenticationMethod.CLIENT_SECRET_BASIC, "secret");
    }

    @Test
    void recordsPreviousIdTokenWhenRefreshSucceeds() {
        Instant now = Instant.now();
        OAuth2RefreshToken refreshToken = new OAuth2RefreshToken("ref-1", now.minusSeconds(60), now.plusSeconds(3600));
        OidcIdToken previousIdToken = new OidcIdToken(
                "id-tok-original", now.minusSeconds(60), now.plusSeconds(600), Map.of("sub", "user-1", "sid", "sid-1"));
        OAuth2Authorization authorization = OAuth2Authorization.withRegisteredClient(registeredClient)
                .id("auth-1")
                .principalName("user-1")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .authorizedScopes(Set.of("openid", "profile"))
                .refreshToken(refreshToken)
                .token(previousIdToken)
                .build();

        OAuth2RefreshTokenAuthenticationToken grant =
                new OAuth2RefreshTokenAuthenticationToken("ref-1", clientAuth, Set.of("openid"), Map.of());
        Authentication expectedResult = mock(Authentication.class);

        when(authorizations.findByToken("ref-1", OAuth2TokenType.REFRESH_TOKEN)).thenReturn(authorization);
        when(store.lock("auth-1")).thenReturn(true);
        when(authorizations.findById("auth-1")).thenReturn(authorization);
        when(identities.live(authorization)).thenReturn(new AuthorizationIdentity.Identity(
                new com.grab.service.authorizationserver.port.outbound.AccountIdentityPort.Subject("user-1", 1L)));
        when(delegate.authenticate(grant)).thenReturn(expectedResult);

        Authentication result = provider.authenticate(grant);

        assertThat(result).isSameAs(expectedResult);
        verify(store).consume("auth-1", refreshToken);
        verify(store).recordRotatedIdToken("auth-1", "id-tok-original");
    }

    @Test
    void skipsRecordingIdTokenWhenAuthorizationHasNone() {
        Instant now = Instant.now();
        OAuth2RefreshToken refreshToken = new OAuth2RefreshToken("ref-2", now.minusSeconds(60), now.plusSeconds(3600));
        OAuth2Authorization authorization = OAuth2Authorization.withRegisteredClient(registeredClient)
                .id("auth-2")
                .principalName("user-1")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .authorizedScopes(Set.of("profile"))
                .refreshToken(refreshToken)
                .build();

        OAuth2RefreshTokenAuthenticationToken grant =
                new OAuth2RefreshTokenAuthenticationToken("ref-2", clientAuth, Set.of("profile"), Map.of());
        Authentication expectedResult = mock(Authentication.class);

        when(authorizations.findByToken("ref-2", OAuth2TokenType.REFRESH_TOKEN)).thenReturn(authorization);
        when(store.lock("auth-2")).thenReturn(true);
        when(authorizations.findById("auth-2")).thenReturn(authorization);
        when(identities.live(authorization)).thenReturn(new AuthorizationIdentity.Identity(
                new com.grab.service.authorizationserver.port.outbound.AccountIdentityPort.Subject("user-1", 1L)));
        when(delegate.authenticate(grant)).thenReturn(expectedResult);

        Authentication result = provider.authenticate(grant);

        assertThat(result).isSameAs(expectedResult);
        verify(store).consume("auth-2", refreshToken);
        verify(store, never()).recordRotatedIdToken(any(), any());
    }
}
