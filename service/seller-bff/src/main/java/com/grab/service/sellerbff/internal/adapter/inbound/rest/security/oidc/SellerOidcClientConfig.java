package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.http.converter.FormHttpMessageConverter;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProvider;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.endpoint.RestClientAuthorizationCodeTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.RestClientRefreshTokenTokenResponseClient;
import org.springframework.security.oauth2.client.http.OAuth2ErrorResponseErrorHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.AuthenticationMethod;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoderFactory;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.net.http.HttpClient;
import java.util.List;
import java.util.Map;

import static com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc.SellerOidcRoutes.AUTHORIZATION_BASE;
import static com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc.SellerOidcRoutes.REGISTRATION_ID;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(SellerOidcProperties.class)
class SellerOidcClientConfig {

    @Bean
    OAuth2AuthorizedClientRepository sellerAuthorizedClientRepository() {
        return new HttpSessionOAuth2AuthorizedClientRepository();
    }

    @Bean
    AuthorizationRequestRepository<OAuth2AuthorizationRequest> sellerAuthorizationRequestRepository() {
        return new StateKeyedHttpSessionAuthorizationRequestRepository();
    }

    @Bean
    DefaultOAuth2AuthorizationRequestResolver sellerAuthorizationRequests(
            ClientRegistrationRepository registrations,
            SellerAuthorizationRequestCustomizer authorizationRequestCustomizer) {
        DefaultOAuth2AuthorizationRequestResolver requests =
                new DefaultOAuth2AuthorizationRequestResolver(registrations, AUTHORIZATION_BASE);
        requests.setAuthorizationRequestCustomizer(authorizationRequestCustomizer);
        return requests;
    }

    @Bean
    ClientHttpRequestFactory sellerIssuerRequests(SellerOidcProperties properties) {
        HttpClient client = HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build();
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(client);
        requests.setReadTimeout(properties.readTimeout());
        return requests;
    }

    private static RestTemplate newIssuerRestTemplate(ClientHttpRequestFactory requestFactory) {
        RestTemplate rest = new RestTemplate(requestFactory);
        rest.getInterceptors().add(traceIdInterceptor());
        return rest;
    }

    static ClientHttpRequestInterceptor traceIdInterceptor() {
        return (request, body, execution) -> {
            String traceId = MDC.get("traceId");
            if (traceId != null && !traceId.isBlank() && !request.getHeaders().containsKey("X-Trace-Id")) {
                request.getHeaders().add("X-Trace-Id", traceId);
            }
            return execution.execute(request, body);
        };
    }

    @Bean
    @ConditionalOnMissingBean(ClientRegistrationRepository.class)
    ClientRegistrationRepository sellerClientRegistrations(SellerOidcProperties properties,
                                                           ClientHttpRequestFactory sellerIssuerRequests) {
        String discoveryUri = properties.metadataUri() == null || properties.metadataUri().isBlank()
                ? properties.issuer() + "/.well-known/openid-configuration" : properties.metadataUri();
        Map<String, Object> metadata;
        try {
            RestTemplate rest = newIssuerRestTemplate(sellerIssuerRequests);
            ResponseEntity<Map<String, Object>> responseEntity = rest.exchange(discoveryUri,
                    HttpMethod.GET, null,
                    new ParameterizedTypeReference<>() {
                    });
            Map<String, Object> response = responseEntity.getBody();
            metadata = response == null ? Map.of() : response;
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Unable to load trusted Seller OIDC provider metadata", exception);
        }
        Object discoveredIssuer = metadata.get("issuer");
        if (discoveredIssuer == null || !properties.issuer().equals(discoveredIssuer.toString())) {
            throw new IllegalArgumentException("Seller OIDC metadata issuer must match grab.seller-oidc.issuer");
        }
        String authorization = endpoint(properties, properties.authorizationEndpoint(), metadata,
                "authorization_endpoint", "authorization-endpoint");
        String token = endpoint(properties, properties.tokenEndpoint(), metadata, "token_endpoint", "token-endpoint");
        String jwks = endpoint(properties, properties.jwkSetEndpoint(), metadata, "jwks_uri", "jwk-set-endpoint");
        String userInfo = optionalEndpoint(properties, properties.userInfoEndpoint(), metadata.get("userinfo_endpoint"));
        ClientRegistration.Builder registration = ClientRegistration.withRegistrationId(REGISTRATION_ID)
                .clientId(properties.clientId())
                .clientSecret(properties.clientSecret())
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri(properties.callback())
                .scope(properties.scopes())
                .authorizationUri(authorization)
                .tokenUri(token)
                .jwkSetUri(jwks)
                .issuerUri(properties.issuer())
                .providerConfigurationMetadata(metadata)
                .clientName("Seller Central");
        if (userInfo != null) {
            registration.userInfoUri(userInfo)
                    .userInfoAuthenticationMethod(AuthenticationMethod.HEADER)
                    .userNameAttributeName("sub");
        }
        return new InMemoryClientRegistrationRepository(registration.build());
    }

    @Bean
    JwtDecoderFactory<ClientRegistration> sellerIdTokenDecoderFactory(SellerOidcProperties properties,
                                                                      ClientHttpRequestFactory sellerIssuerRequests) {
        return registration -> {
            RestTemplate jwks = newIssuerRestTemplate(sellerIssuerRequests);
            String jwkSetUri = registration.getProviderDetails().getJwkSetUri();
            NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri)
                    .jwsAlgorithm(SignatureAlgorithm.RS256)
                    .restOperations(jwks).build();
            OAuth2TokenValidator<Jwt> issuer = JwtValidators.createDefaultWithIssuer(properties.issuer());
            OAuth2TokenValidator<Jwt> audience = new JwtClaimValidator<>("aud", values ->
                    values instanceof List<?> audiences && audiences.contains(registration.getClientId()));
            decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(issuer, audience));
            return decoder;
        };
    }

    @Bean
    OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> sellerAuthorizationCodeClient(
            ClientHttpRequestFactory sellerIssuerRequests) {
        RestClient restClient = newTokenRestClient(sellerIssuerRequests);
        RestClientAuthorizationCodeTokenResponseClient client =
                new RestClientAuthorizationCodeTokenResponseClient();
        client.setRestClient(restClient);
        return client;
    }

    @Bean
    OAuth2AuthorizedClientManager sellerAuthorizedClientManager(
            ClientRegistrationRepository registrations,
            OAuth2AuthorizedClientRepository authorizedClients,
            ClientHttpRequestFactory sellerIssuerRequests) {
        RestClient restClient = newTokenRestClient(sellerIssuerRequests);
        RestClientRefreshTokenTokenResponseClient refreshClient = new RestClientRefreshTokenTokenResponseClient();
        refreshClient.setRestClient(restClient);
        OAuth2AuthorizedClientProvider provider = OAuth2AuthorizedClientProviderBuilder.builder()
                .refreshToken(config -> config.accessTokenResponseClient(refreshClient))
                .build();
        DefaultOAuth2AuthorizedClientManager manager =
                new DefaultOAuth2AuthorizedClientManager(registrations, authorizedClients);
        manager.setAuthorizedClientProvider(provider);
        return manager;
    }

    private static RestClient newTokenRestClient(ClientHttpRequestFactory sellerIssuerRequests) {
        return RestClient.builder()
                .requestFactory(sellerIssuerRequests)
                .requestInterceptor(traceIdInterceptor())
                .messageConverters(converters -> {
                    converters.clear();
                    converters.add(new FormHttpMessageConverter());
                    converters.add(new OAuth2AccessTokenResponseHttpMessageConverter());
                })
                .defaultStatusHandler(new OAuth2ErrorResponseErrorHandler())
                .build();
    }

    private static String endpoint(SellerOidcProperties properties, String configured,
                                   Map<String, Object> metadata, String metadataKey, String propertyKey) {
        String endpoint = configured;
        if (endpoint == null || endpoint.isBlank()) {
            Object discovered = metadata.get(metadataKey);
            endpoint = discovered == null ? null : discovered.toString();
        }
        if (endpoint == null || endpoint.isBlank()) {
            throw new IllegalArgumentException("grab.seller-oidc." + propertyKey
                    + " or trusted issuer metadata " + metadataKey + " is required");
        }
        return validateEndpoint(properties, endpoint, propertyKey);
    }

    private static String optionalEndpoint(SellerOidcProperties properties, String configured, Object discovered) {
        String endpoint = configured;
        if (endpoint == null || endpoint.isBlank()) {
            endpoint = discovered == null ? null : discovered.toString();
        }
        return endpoint == null || endpoint.isBlank()
                ? null : validateEndpoint(properties, endpoint, "user-info-endpoint");
    }

    private static String validateEndpoint(SellerOidcProperties properties, String endpoint, String propertyKey) {
        URI uri;
        try {
            uri = URI.create(endpoint);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("grab.seller-oidc." + propertyKey
                    + " must be an absolute HTTP(S) URL", exception);
        }
        URI issuerUri = URI.create(properties.issuer());
        boolean secureIssuer = "https".equalsIgnoreCase(issuerUri.getScheme());
        if (uri.getHost() == null || uri.getUserInfo() != null || uri.getFragment() != null
                || secureIssuer && !"https".equalsIgnoreCase(uri.getScheme())
                || !("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalArgumentException("grab.seller-oidc." + propertyKey
                    + " must be an absolute HTTP(S) URL without credentials or fragments");
        }
        return uri.toASCIIString();
    }
}
