package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SellerOidcClientConfigTest {

    private PendingContextSwitchStore pendingContextSwitchStore;
    private DefaultOAuth2AuthorizationRequestResolver resolver;

    @BeforeEach
    void setUp() {
        ClientRegistration registration = ClientRegistration.withRegistrationId(SellerOidcRoutes.REGISTRATION_ID)
                .clientId("seller")
                .clientSecret("secret")
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://localhost:8080/login/oauth2/code/seller")
                .scope("openid", "profile", "email")
                .authorizationUri("http://localhost:9000/oauth2/authorize")
                .tokenUri("http://localhost:9000/oauth2/token")
                .jwkSetUri("http://localhost:9000/oauth2/jwks")
                .issuerUri("http://localhost:9000")
                .build();
        ClientRegistrationRepository registrations = new InMemoryClientRegistrationRepository(registration);
        pendingContextSwitchStore = new HttpSessionPendingContextSwitchStore();
        SellerAuthorizationRequestCustomizer customizer =
                new SellerAuthorizationRequestCustomizer(pendingContextSwitchStore);
        SellerOidcClientConfig config = new SellerOidcClientConfig();
        resolver = config.sellerAuthorizationRequests(registrations, customizer);
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void consumesPendingAssignmentFromSessionAndForwardsWithPromptSelectContext() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", SellerOidcRoutes.LOGIN);
        request.setServletPath(SellerOidcRoutes.LOGIN);
        request.setParameter("prompt", SellerOidcRoutes.PROMPT_SELECT_CONTEXT);
        pendingContextSwitchStore.store(request, "assign-99");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        OAuth2AuthorizationRequest resolved = resolver.resolve(request);

        assertThat(resolved).isNotNull();
        Map<String, Object> additionalParameters = resolved.getAdditionalParameters();
        assertThat(additionalParameters.get("prompt")).isEqualTo(SellerOidcRoutes.PROMPT_SELECT_CONTEXT);
        assertThat(additionalParameters.get(SellerOidcRoutes.PARAM_ASSIGNMENT_ID)).isEqualTo("assign-99");
        assertThat(pendingContextSwitchStore.consume(request)).isEmpty();
    }

    @Test
    void ignoresRawAssignmentIdQueryParameterWithoutSessionAttribute() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", SellerOidcRoutes.LOGIN);
        request.setServletPath(SellerOidcRoutes.LOGIN);
        request.setParameter("prompt", SellerOidcRoutes.PROMPT_SELECT_CONTEXT);
        request.setParameter(SellerOidcRoutes.PARAM_ASSIGNMENT_ID, "forged-assignment");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        OAuth2AuthorizationRequest resolved = resolver.resolve(request);

        assertThat(resolved).isNotNull();
        Map<String, Object> additionalParameters = resolved.getAdditionalParameters();
        assertThat(additionalParameters.get("prompt")).isEqualTo(SellerOidcRoutes.PROMPT_SELECT_CONTEXT);
        assertThat(additionalParameters).doesNotContainKey(SellerOidcRoutes.PARAM_ASSIGNMENT_ID);
    }

    @Test
    void doesNotForwardPendingAssignmentOnRegularLoginWithoutSelectContextPrompt() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", SellerOidcRoutes.LOGIN);
        request.setServletPath(SellerOidcRoutes.LOGIN);
        pendingContextSwitchStore.store(request, "assign-99");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        OAuth2AuthorizationRequest resolved = resolver.resolve(request);

        assertThat(resolved).isNotNull();
        Map<String, Object> additionalParameters = resolved.getAdditionalParameters();
        assertThat(additionalParameters).doesNotContainKey("prompt");
        assertThat(additionalParameters).doesNotContainKey(SellerOidcRoutes.PARAM_ASSIGNMENT_ID);
        assertThat(pendingContextSwitchStore.consume(request)).contains("assign-99");
    }
}
