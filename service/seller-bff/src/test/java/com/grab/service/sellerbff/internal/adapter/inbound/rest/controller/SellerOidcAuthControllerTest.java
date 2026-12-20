package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.framework.cqrs.query.Query;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerLogoutResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc.SellerOidcRoutes;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc.SellerOidcTokenRevocationService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerOidcAuthCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerOidcAuthQueryService;
import com.grab.service.sellerbff.internal.adapter.outbound.http.SellerOidcProviderHttpClientAdapter;
import com.grab.service.sellerbff.internal.adapter.outbound.http.SellerOidcProviderProperties;
import com.grab.service.sellerbff.internal.query.handler.GetOidcRegisterUriQueryHandler;
import com.grab.service.sellerbff.internal.query.handler.ResolveOidcLogoutUriQueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerOidcQueries.GetOidcRegisterUriQuery;
import com.grab.service.sellerbff.internal.query.model.SellerOidcQueries.ResolveOidcLogoutUriQuery;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.reactive.function.client.WebClient;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SellerOidcAuthControllerTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @SuppressWarnings("unchecked")
    void logoutRevokesTokensClearsSessionAndReturnsLogoutResponseRecord() {
        SellerOidcProviderProperties providerProperties = new SellerOidcProviderProperties(
                "http://localhost:9000",
                "seller",
                "secret",
                URI.create("http://localhost:5173/"),
                null,
                null,
                null,
                Duration.ofSeconds(2),
                Duration.ofSeconds(6)
        );
        SellerOidcProviderHttpClientAdapter oidcAdapter = new SellerOidcProviderHttpClientAdapter(
                providerProperties,
                WebClient.builder()
        );
        GetOidcRegisterUriQueryHandler registerHandler = new GetOidcRegisterUriQueryHandler(oidcAdapter);
        ResolveOidcLogoutUriQueryHandler logoutUriHandler = new ResolveOidcLogoutUriQueryHandler(oidcAdapter);
        QueryBus queryBus = new QueryBus() {
            @Override
            @SuppressWarnings("unchecked")
            public <R> R dispatch(Query<R> query) {
                if (query instanceof GetOidcRegisterUriQuery registerQuery) {
                    return (R) registerHandler.handle(registerQuery);
                }
                if (query instanceof ResolveOidcLogoutUriQuery logoutQuery) {
                    return (R) logoutUriHandler.handle(logoutQuery);
                }
                throw new AssertionError("Unexpected query: " + query);
            }
        };

        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        OidcIdToken idToken = new OidcIdToken("id-token-val", now, now.plusSeconds(300), Map.of("sub", "user-1"));
        OidcUser oidcUser = new DefaultOidcUser(List.of(), idToken);
        OAuth2AuthenticationToken authentication = new OAuth2AuthenticationToken(
                oidcUser, List.of(), SellerOidcRoutes.REGISTRATION_ID
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        URI expectedLogoutUri = URI.create(
                "http://localhost:9000/connect/logout?id_token_hint=id-token-val&post_logout_redirect_uri=http://localhost:5173/"
        );
        SellerOidcTokenRevocationService revocationService = mock(SellerOidcTokenRevocationService.class);
        when(revocationService.resolveLogoutDestination(authentication)).thenReturn(expectedLogoutUri);

        ClientRegistrationRepository registrations = mock(ClientRegistrationRepository.class);
        ObjectProvider<ClientRegistrationRepository> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(registrations);

        ClientRegistration registration = ClientRegistration.withRegistrationId(SellerOidcRoutes.REGISTRATION_ID)
                .clientId("seller")
                .clientSecret("secret")
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://localhost:8080/login/oauth2/code/seller")
                .scope("openid")
                .authorizationUri("http://localhost:9000/oauth2/authorize")
                .tokenUri("http://localhost:9000/oauth2/token")
                .jwkSetUri("http://localhost:9000/oauth2/jwks")
                .providerConfigurationMetadata(Map.of("end_session_endpoint", "http://localhost:9000/connect/logout"))
                .build();
        when(registrations.findByRegistrationId(SellerOidcRoutes.REGISTRATION_ID)).thenReturn(registration);

        SellerOidcAuthQueryService queryService = new SellerOidcAuthQueryService(queryBus, provider);
        SellerOidcAuthCommandService commandService = new SellerOidcAuthCommandService(revocationService);
        SellerOidcAuthController controller = new SellerOidcAuthController(queryService, commandService);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/identity/auth/logout");
        MockHttpServletResponse response = new MockHttpServletResponse();

        ResponseEntity<EntityModel<SellerLogoutResponse>> entity = controller.logout(authentication, request, response);

        assertThat(entity.getStatusCode().value()).isEqualTo(200);
        assertThat(entity.getBody()).isNotNull();
        SellerLogoutResponse content = entity.getBody().getContent();
        assertThat(content).isNotNull();
        assertThat(content.logoutUrl()).isEqualTo(expectedLogoutUri.toString());
        verify(revocationService).resolveLogoutDestination(authentication);
        verify(revocationService).revokeForSession(authentication, request, response);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}
