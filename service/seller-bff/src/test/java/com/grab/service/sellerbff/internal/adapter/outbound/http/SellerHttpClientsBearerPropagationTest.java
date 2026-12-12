package com.grab.service.sellerbff.internal.adapter.outbound.http;

import com.grab.framework.security.AccessContext;
import com.grab.framework.security.AuthenticatedActor;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc.SellerOidcRoutes;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class SellerHttpClientsBearerPropagationTest {

    @AfterEach
    void cleanUp() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void forwardsOAuth2AccessTokenOnOutboundWebClientRequests() {
        ClientRegistration registration = ClientRegistration.withRegistrationId(SellerOidcRoutes.REGISTRATION_ID)
                .clientId("seller-bff")
                .clientSecret("secret")
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://localhost:8080/login/oauth2/code/seller")
                .scope("openid", "profile", "email")
                .authorizationUri("http://localhost:9000/oauth2/authorize")
                .tokenUri("http://localhost:9000/oauth2/token")
                .jwkSetUri("http://localhost:9000/oauth2/jwks")
                .build();
        ClientRegistrationRepository registrations = new InMemoryClientRegistrationRepository(registration);
        OAuth2AuthorizedClientRepository repository = new HttpSessionOAuth2AuthorizedClientRepository();
        DefaultOAuth2AuthorizedClientManager manager = new DefaultOAuth2AuthorizedClientManager(registrations, repository);
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder().refreshToken().build());

        AuthenticatedActor actor = new AuthenticatedActor(
                "plat-1",
                "http://localhost:9000",
                "sub-1",
                "seller@grab.test",
                Set.of("MERCHANT_OWNER"),
                Set.of("INVENTORY_WRITE"),
                new AccessContext("assign-1", "merchant.account", "mer-9"),
                1L
        );
        SellerSecurityPrincipal principal = new SellerSecurityPrincipal(actor);
        OAuth2AuthenticationToken authentication = new OAuth2AuthenticationToken(
                principal,
                principal.getAuthorities(),
                SellerOidcRoutes.REGISTRATION_ID
        );

        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        MockHttpServletResponse servletResponse = new MockHttpServletResponse();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(servletRequest, servletResponse));

        OAuth2AccessToken accessToken = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER,
                "seller-jwt-token-xyz",
                Instant.now().minusSeconds(10),
                Instant.now().plusSeconds(600)
        );
        OAuth2AuthorizedClient authorizedClient = new OAuth2AuthorizedClient(
                registration,
                authentication.getName(),
                accessToken
        );
        repository.saveAuthorizedClient(authorizedClient, authentication, servletRequest, servletResponse);

        SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
        securityContext.setAuthentication(authentication);
        SecurityContextHolder.setContext(securityContext);

        AtomicReference<ClientRequest> captured = new AtomicReference<>();
        ExchangeFunction recordingExchange = clientRequest -> {
            captured.set(clientRequest);
            return Mono.just(ClientResponse.create(HttpStatus.OK).build());
        };
        WebClient.Builder builder = WebClient.builder().exchangeFunction(recordingExchange);
        SellerHttpClientsProperties.ClientProperties clientProps =
                new SellerHttpClientsProperties.ClientProperties("http://merchandising-service:8082", Duration.ofSeconds(2), Duration.ofSeconds(5));
        SellerHttpClientsProperties props = new SellerHttpClientsProperties(clientProps, clientProps, clientProps, clientProps);

        SellerHttpClientsConfig config = new SellerHttpClientsConfig();
        WebClient merchandisingClient = config.merchandisingWebClient(
                builder,
                props,
                new StaticObjectProvider<>(manager)
        );

        merchandisingClient.get().uri("/internal/v1/inventory/facilities/locations").retrieve().toBodilessEntity().block();

        assertThat(captured.get()).isNotNull();
        assertThat(captured.get().headers().getFirst(HttpHeaders.AUTHORIZATION))
                .isEqualTo("Bearer seller-jwt-token-xyz");
    }

    private static final class StaticObjectProvider<T> implements ObjectProvider<T> {
        private final T instance;

        private StaticObjectProvider(T instance) {
            this.instance = instance;
        }

        @Override
        public T getObject(Object... args) {
            return instance;
        }

        @Override
        public T getIfAvailable() {
            return instance;
        }

        @Override
        public T getIfUnique() {
            return instance;
        }

        @Override
        public T getObject() {
            return instance;
        }
    }
}
