package com.grab.service.authorizationserver.adapter.inbound.web;

import com.grab.service.authorizationserver.core.user.ContextSelectionService;
import com.grab.service.authorizationserver.core.user.SelectedContext;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ContextSelectionFilterTest {
    private ContextSelectionService contextService;
    private SelectedContextSessionStore sessionStore;
    private RequestCache requestCache;
    private ContextSelectionFilter filter;

    @BeforeEach
    void setUp() {
        contextService = mock(ContextSelectionService.class);
        sessionStore = new HttpSessionSelectedContextStore();
        requestCache = new HttpSessionRequestCache();
        filter = new ContextSelectionFilter(contextService, sessionStore, requestCache);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void ignoresNonAuthorizePaths() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/login");
        request.setServletPath("/login");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verifyNoInteractions(contextService);
    }

    @Test
    void ignoresUnauthenticatedRequests() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/oauth2/authorize");
        request.setServletPath("/oauth2/authorize");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verifyNoInteractions(contextService);
    }

    @Test
    void autoSelectsOnboardingWhenServiceResolvesOnboarding() throws Exception {
        String userId = "iam-user-new";
        UsernamePasswordAuthenticationToken auth = UsernamePasswordAuthenticationToken.authenticated(userId, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);

        SelectedContext onboarding = SelectedContext.onboarding("platform-new");
        when(contextService.resolveAutomaticOrRequested(userId, null)).thenReturn(Optional.of(onboarding));

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/oauth2/authorize");
        request.setServletPath("/oauth2/authorize");
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        Optional<SelectedContext> stored = sessionStore.find(request);
        assertThat(stored).contains(onboarding);
        assertThat(response.getRedirectedUrl()).isNull();
    }

    @Test
    void redirectsToSelectContextPromptWhenManualSelectionIsRequired() throws Exception {
        String userId = "iam-user-multi";
        UsernamePasswordAuthenticationToken auth = UsernamePasswordAuthenticationToken.authenticated(userId, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);

        when(contextService.resolveAutomaticOrRequested(userId, null)).thenReturn(Optional.empty());

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/oauth2/authorize");
        request.setServletPath("/oauth2/authorize");
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getRedirectedUrl()).isEqualTo("/oauth2/select-context");
        assertThat(sessionStore.find(request)).isEmpty();
    }

    @Test
    void clearsExistingContextWhenPromptSelectContextIsRequested() throws Exception {
        String userId = "iam-user-prompt";
        UsernamePasswordAuthenticationToken auth = UsernamePasswordAuthenticationToken.authenticated(userId, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);

        when(contextService.resolveAutomaticOrRequested(userId, null)).thenReturn(Optional.empty());

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/oauth2/authorize");
        request.setServletPath("/oauth2/authorize");
        request.setParameter("prompt", "select_context");
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);
        SelectedContext prior = new SelectedContext("assign-1", "platform-prompt", "merchant.account",
                "m-1", "MERCHANT_OWNER", "Merchant 1", Set.of(), false);
        sessionStore.save(request, prior);

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getRedirectedUrl()).isEqualTo("/oauth2/select-context");
        assertThat(sessionStore.find(request)).isEmpty();
    }

    @Test
    void preselectsValidAssignmentWhenPromptSelectContextAndAssignmentIdProvided() throws Exception {
        String userId = "iam-user-direct";
        UsernamePasswordAuthenticationToken auth = UsernamePasswordAuthenticationToken.authenticated(userId, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);

        SelectedContext prior = new SelectedContext("assign-1", "platform-direct", "merchant.account",
                "m-1", "MERCHANT_OWNER", "Merchant 1", Set.of(), false);
        SelectedContext target = new SelectedContext("assign-2", "platform-direct", "merchant.storefront",
                "s-2", "STORE_MANAGER", "Store 2", Set.of("inventory:read"), false);
        when(contextService.resolveAutomaticOrRequested(userId, "assign-2")).thenReturn(Optional.of(target));

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/oauth2/authorize");
        request.setServletPath("/oauth2/authorize");
        request.setParameter("prompt", "select_context");
        request.setParameter(ContextSelectionFilter.PARAM_ASSIGNMENT_ID, "assign-2");
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);
        sessionStore.save(request, prior);

        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(sessionStore.find(request)).contains(target);
        assertThat(response.getRedirectedUrl()).isNull();
        verify(chain).doFilter(request, response);
    }

    @Test
    void fallsBackToSelectionPageWhenRequestedAssignmentIdIsInvalid() throws Exception {
        String userId = "iam-user-invalid";
        UsernamePasswordAuthenticationToken auth = UsernamePasswordAuthenticationToken.authenticated(userId, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);

        when(contextService.resolveAutomaticOrRequested(userId, "assign-revoked")).thenReturn(Optional.empty());

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/oauth2/authorize");
        request.setServletPath("/oauth2/authorize");
        request.setParameter("prompt", "select_context");
        request.setParameter(ContextSelectionFilter.PARAM_ASSIGNMENT_ID, "assign-revoked");
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getRedirectedUrl()).isEqualTo("/oauth2/select-context");
        assertThat(sessionStore.find(request)).isEmpty();
    }

    @Test
    void preservesSelectedContextAndAvoidsLoopWhenJustSelectedFlagIsPresent() throws Exception {
        String userId = "iam-user-return";
        UsernamePasswordAuthenticationToken auth = UsernamePasswordAuthenticationToken.authenticated(userId, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);

        SelectedContext chosen = new SelectedContext("assign-2", "platform-return", "merchant.storefront",
                "s-2", "STORE_MANAGER", "Store 2", Set.of(), false);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/oauth2/authorize");
        request.setServletPath("/oauth2/authorize");
        request.setParameter("prompt", "select_context");
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);
        sessionStore.saveAndMarkJustSelected(request, chosen);

        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getRedirectedUrl()).isNull();
        assertThat(sessionStore.find(request)).contains(chosen);
        assertThat(sessionStore.consumeJustSelected(request)).isFalse();
        verify(chain).doFilter(request, response);
        verifyNoInteractions(contextService);
    }
}
