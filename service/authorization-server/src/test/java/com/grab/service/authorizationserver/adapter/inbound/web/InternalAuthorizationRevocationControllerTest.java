package com.grab.service.authorizationserver.adapter.inbound.web;

import com.grab.service.authorizationserver.adapter.inbound.web.InternalAuthorizationRevocationController.RevokeScopeUserRequest;
import com.grab.service.authorizationserver.adapter.outbound.oauth2.OAuth2ScopeSessionRevokerAdapter;
import com.grab.service.authorizationserver.application.port.inbound.RevokeScopeAuthorizationsUseCase;
import com.grab.service.authorizationserver.application.port.outbound.ScopeSessionRevokerPort;
import com.grab.service.authorizationserver.application.service.RevokeScopeAuthorizationsService;
import com.grab.service.authorizationserver.config.AuthorizationClientPolicies;
import com.grab.service.authorizationserver.config.AuthorizationClientProperties;
import com.grab.service.authorizationserver.config.AuthorizationClientProperties.Client;
import com.grab.service.authorizationserver.core.user.IamAccessContextRepository;
import com.grab.service.authorizationserver.core.user.IamUser;
import com.grab.service.authorizationserver.core.user.IamUserRepository;
import com.grab.service.authorizationserver.core.user.SelectedContext;
import com.grab.service.authorizationserver.port.outbound.GrantFamilyStorePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InternalAuthorizationRevocationControllerTest {

    private RegisteredClientRepository registeredClients;
    private AuthorizationClientPolicies clientPolicies;
    private PasswordEncoder passwordEncoder;
    private IamUserRepository users;
    private IamAccessContextRepository accessContexts;
    private GrantFamilyStorePort grantFamilies;
    private OAuth2AuthorizationService authorizations;
    private InternalAuthorizationRevocationController controller;

    @BeforeEach
    void setUp() {
        registeredClients = mock(RegisteredClientRepository.class);
        String hash = "{bcrypt}" + new BCryptPasswordEncoder(4).encode("raw-secret");
        Client clientPolicy = new Client(
                "seller-bff",
                "Seller BFF",
                hash,
                List.of("https://seller.example/callback"),
                List.of(),
                List.of("openid"),
                "seller-api",
                null,
                null,
                null
        );
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("prod");
        clientPolicies = new AuthorizationClientPolicies(new AuthorizationClientProperties(List.of(clientPolicy)), environment);
        passwordEncoder = mock(PasswordEncoder.class);
        users = mock(IamUserRepository.class);
        accessContexts = mock(IamAccessContextRepository.class);
        grantFamilies = mock(GrantFamilyStorePort.class);
        authorizations = mock(OAuth2AuthorizationService.class);
        ScopeSessionRevokerPort revoker = new OAuth2ScopeSessionRevokerAdapter(grantFamilies, authorizations);
        RevokeScopeAuthorizationsUseCase useCase = new RevokeScopeAuthorizationsService(users, accessContexts, revoker);
        controller = new InternalAuthorizationRevocationController(
                registeredClients, clientPolicies, passwordEncoder, useCase
        );
    }

    @Test
    void rejectsUnauthorizedClient() {
        ResponseEntity<Void> response = controller.revokeScopeUserAuthorizations(
                null,
                new RevokeScopeUserRequest("plat-1", "merchant.account", "mer-1")
        );
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void revokesMatchingScopeContextAndAuthorizations() {
        RegisteredClient client = RegisteredClient.withId("c-1")
                .clientId("seller-bff")
                .clientSecret("encoded-secret")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://localhost:8080/callback")
                .build();
        when(registeredClients.findByClientId("seller-bff")).thenReturn(client);
        when(passwordEncoder.matches("raw-secret", "encoded-secret")).thenReturn(true);

        IamUser user = new IamUser(
                "iam-1", "seller", "seller@grab.test", "hash", "Sam", "Lee",
                true, "plat-1", 1L, Set.of(), Instant.now(), Instant.now()
        );
        when(users.findByPlatformUserId("plat-1")).thenReturn(Optional.of(user));
        when(grantFamilies.findAuthorizationIdsByPrincipalName("iam-1")).thenReturn(List.of("auth-match", "auth-other"));
        when(grantFamilies.inTransaction(any())).thenAnswer(invocation -> {
            Supplier<?> supplier = invocation.getArgument(0);
            return supplier.get();
        });
        when(grantFamilies.lock("auth-match")).thenReturn(true);
        when(grantFamilies.lock("auth-other")).thenReturn(true);

        OAuth2Authorization matchingAuth = authorization("auth-match", "iam-1", "mer-1", client);
        OAuth2Authorization otherScopeAuth = authorization("auth-other", "iam-1", "mer-2", client);
        when(authorizations.findById("auth-match")).thenReturn(matchingAuth);
        when(authorizations.findById("auth-other")).thenReturn(otherScopeAuth);

        String basic = "Basic " + Base64.getEncoder().encodeToString("seller-bff:raw-secret".getBytes(StandardCharsets.UTF_8));
        ResponseEntity<Void> response = controller.revokeScopeUserAuthorizations(
                basic,
                new RevokeScopeUserRequest("plat-1", "merchant.account", "mer-1")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(accessContexts).deleteByUserIdAndScope("iam-1", "merchant.account", "mer-1");
        verify(authorizations).save(any(OAuth2Authorization.class));
        verify(authorizations, never()).save(otherScopeAuth);
    }

    private static OAuth2Authorization authorization(
            String id,
            String principalName,
            String scopeId,
            RegisteredClient client
    ) {
        OAuth2AccessToken accessToken = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER, "at-" + id, Instant.now(), Instant.now().plusSeconds(300)
        );
        OAuth2RefreshToken refreshToken = new OAuth2RefreshToken(
                "rt-" + id, Instant.now(), Instant.now().plusSeconds(3600)
        );
        OAuth2Authorization base = OAuth2Authorization.withRegisteredClient(client)
                .id(id)
                .principalName(principalName)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .build();
        SelectedContext context = new SelectedContext(
                "assign-" + scopeId, "plat-1", "merchant.account", scopeId, "STAFF", "Store", Set.of(), false
        );
        return context.storeIn(base);
    }
}
