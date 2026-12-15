package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.port.outbound.SellerSessionRevocationOutboundPort;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SellerScopeSessionIndexerTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void recordsScopeSessionOncePerIndexedScopeKey() {
        SellerSessionRevocationOutboundPort revocationPort = mock(SellerSessionRevocationOutboundPort.class);
        SellerScopeSessionIndexer indexer = new SellerScopeSessionIndexer(providerOf(revocationPort));
        MockHttpSession session = new MockHttpSession(null, "sess-1");
        UsernamePasswordAuthenticationToken auth = authWithScope("merchant", "m-1", "user-1");

        indexer.indexIfPresent(session, auth);
        indexer.indexIfPresent(session, auth);

        verify(revocationPort, times(1)).recordScopeSession("merchant", "m-1", "user-1", "sess-1");
        assertThat(session.getAttribute(SellerScopeSessionIndexer.INDEXED_SCOPE_KEY_ATTRIBUTE))
                .isEqualTo("merchant:m-1:user-1");
    }

    @Test
    void reRecordsWhenScopeChangesOnSameSession() {
        SellerSessionRevocationOutboundPort revocationPort = mock(SellerSessionRevocationOutboundPort.class);
        SellerScopeSessionIndexer indexer = new SellerScopeSessionIndexer(providerOf(revocationPort));
        MockHttpSession session = new MockHttpSession(null, "sess-1");

        indexer.indexIfPresent(session, authWithScope("merchant", "m-1", "user-1"));
        indexer.indexIfPresent(session, authWithScope("merchant", "m-2", "user-1"));

        verify(revocationPort).recordScopeSession("merchant", "m-1", "user-1", "sess-1");
        verify(revocationPort).recordScopeSession("merchant", "m-2", "user-1", "sess-1");
        assertThat(session.getAttribute(SellerScopeSessionIndexer.INDEXED_SCOPE_KEY_ATTRIBUTE))
                .isEqualTo("merchant:m-2:user-1");
    }

    @Test
    void skipsWhenPortSessionOrContextIsMissing() {
        SellerScopeSessionIndexer missingPortIndexer = new SellerScopeSessionIndexer(providerOf(null));
        missingPortIndexer.indexIfPresent(new MockHttpSession(), authWithScope("merchant", "m-1", "user-1"));

        SellerSessionRevocationOutboundPort revocationPort = mock(SellerSessionRevocationOutboundPort.class);
        SellerScopeSessionIndexer indexer = new SellerScopeSessionIndexer(providerOf(revocationPort));

        indexer.indexIfPresent(null, authWithScope("merchant", "m-1", "user-1"));
        indexer.indexIfPresent(new MockHttpSession(), null);
        indexer.indexIfPresent(new MockHttpSession(), new UsernamePasswordAuthenticationToken("plain-user", ""));
        indexer.indexIfPresent(new MockHttpSession(), authWithoutScope("user-1"));

        verifyNoInteractions(revocationPort);
    }

    @Test
    void filterIndexesCurrentSecurityContextAndContinuesChain() throws Exception {
        SellerSessionRevocationOutboundPort revocationPort = mock(SellerSessionRevocationOutboundPort.class);
        SellerScopeSessionIndexer indexer = new SellerScopeSessionIndexer(providerOf(revocationPort));
        SellerScopeSessionIndexingFilter filter = new SellerScopeSessionIndexingFilter(indexer);

        MockHttpSession session = new MockHttpSession(null, "sess-filter");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/merchants");
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain filterChain = mock(FilterChain.class);

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authWithScope("merchant", "m-9", "user-9"));
        SecurityContextHolder.setContext(context);

        filter.doFilter(request, response, filterChain);

        verify(revocationPort).recordScopeSession("merchant", "m-9", "user-9", "sess-filter");
        verify(filterChain).doFilter(request, response);
    }

    @SuppressWarnings("unchecked")
    private static ObjectProvider<SellerSessionRevocationOutboundPort> providerOf(
            SellerSessionRevocationOutboundPort port
    ) {
        ObjectProvider<SellerSessionRevocationOutboundPort> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(port);
        return provider;
    }

    private static UsernamePasswordAuthenticationToken authWithScope(
            String scopeKey,
            String scopeId,
            String userId
    ) {
        AuthenticatedActor actor = new AuthenticatedActor(
                userId,
                "http://localhost:9000",
                userId,
                "seller@grab.com",
                Set.of(),
                Set.of(),
                new AccessContext("assign-1", scopeKey, scopeId),
                0L
        );
        return new UsernamePasswordAuthenticationToken(new SellerSecurityPrincipal(actor), "", List.of());
    }

    private static UsernamePasswordAuthenticationToken authWithoutScope(String userId) {
        AuthenticatedActor actor = new AuthenticatedActor(
                userId,
                "http://localhost:9000",
                userId,
                "seller@grab.com",
                Set.of(),
                Set.of(),
                null,
                0L
        );
        return new UsernamePasswordAuthenticationToken(new SellerSecurityPrincipal(actor), "", List.of());
    }
}
