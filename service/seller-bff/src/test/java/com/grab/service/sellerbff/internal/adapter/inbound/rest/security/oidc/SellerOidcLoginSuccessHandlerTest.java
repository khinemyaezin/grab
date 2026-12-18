package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.port.outbound.SellerSessionRevocationOutboundPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SellerOidcLoginSuccessHandlerTest {

    @Test
    @SuppressWarnings("unchecked")
    void recordsScopeSessionAndRedirectsToUi() throws Exception {
        SellerOidcProperties properties = new SellerOidcProperties(
                "http://localhost:9000",
                "seller-bff",
                List.of("openid", "profile"),
                "seller",
                "secret",
                "seller",
                "secret",
                "http://localhost:8080/login/oauth2/code/seller",
                URI.create("http://localhost:5173/dashboard"),
                URI.create("http://localhost:5173/logged-out"),
                null, null, null, null, null, null, null, null, null,
                false,
                "GRAB_SELLER_SESSION",
                "grab:seller",
                Duration.ofDays(7),
                Duration.ofSeconds(2),
                Duration.ofSeconds(6),
                Duration.ofSeconds(5),
                Duration.ofSeconds(30),
                Duration.ofSeconds(5),
                Duration.ofMinutes(10),
                Duration.ofSeconds(60),
                50
        );
        SellerSessionRevocationOutboundPort revocationPort = mock(SellerSessionRevocationOutboundPort.class);
        ObjectProvider<SellerSessionRevocationOutboundPort> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(revocationPort);
        SellerScopeSessionIndexer indexer = new SellerScopeSessionIndexer(provider);
        SellerOidcLoginSuccessHandler handler = new SellerOidcLoginSuccessHandler(properties, indexer);

        MockHttpSession session = new MockHttpSession(null, "sess-login");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", SellerOidcRoutes.CALLBACK);
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        AuthenticatedActor actor = new AuthenticatedActor(
                "user-1",
                "http://localhost:9000",
                "user-1",
                "seller@grab.com",
                Set.of(),
                Set.of(),
                new AccessContext("assign-1", "merchant", "m-42"),
                0L
        );
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                new SellerSecurityPrincipal(actor),
                "",
                List.of()
        );

        handler.onAuthenticationSuccess(request, response, authentication);

        verify(revocationPort).recordScopeSession("merchant", "m-42", "user-1", "sess-login");
        assertThat(session.getAttribute(SellerScopeSessionIndexer.INDEXED_SCOPE_KEY_ATTRIBUTE))
                .isEqualTo("merchant:m-42:user-1");
        assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:5173/dashboard");
    }
}
