package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;

import static org.assertj.core.api.Assertions.assertThat;

class StateKeyedHttpSessionAuthorizationRequestRepositoryTest {

    private final StateKeyedHttpSessionAuthorizationRequestRepository repository =
            new StateKeyedHttpSessionAuthorizationRequestRepository();

    @Test
    void preservesMultipleConcurrentStatesAndRemovesMatchedEntryOnly() {
        MockHttpSession session = new MockHttpSession();
        OAuth2AuthorizationRequest first = authRequest("state-1");
        OAuth2AuthorizationRequest second = authRequest("state-2");

        save(session, first);
        save(session, second);

        MockHttpServletRequest firstCallback = callbackRequest(session, "state-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        OAuth2AuthorizationRequest loadedFirst = repository.loadAuthorizationRequest(firstCallback);
        assertThat(loadedFirst).isSameAs(first);

        OAuth2AuthorizationRequest removedFirst = repository.removeAuthorizationRequest(firstCallback, response);
        assertThat(removedFirst).isSameAs(first);
        assertThat(repository.loadAuthorizationRequest(firstCallback)).isNull();

        MockHttpServletRequest secondCallback = callbackRequest(session, "state-2");
        OAuth2AuthorizationRequest removedSecond = repository.removeAuthorizationRequest(secondCallback, response);
        assertThat(removedSecond).isSameAs(second);
        assertThat(session.getAttribute(
                StateKeyedHttpSessionAuthorizationRequestRepository.SESSION_ATTR_AUTHORIZATION_REQUESTS))
                .isNull();
    }

    @Test
    void evictsOldestEntryWhenPendingLimitExceeded() {
        MockHttpSession session = new MockHttpSession();
        int total = StateKeyedHttpSessionAuthorizationRequestRepository.MAX_PENDING_REQUESTS + 2;
        for (int index = 0; index < total; index++) {
            save(session, authRequest("state-" + index));
        }

        assertThat(repository.loadAuthorizationRequest(callbackRequest(session, "state-0"))).isNull();
        assertThat(repository.loadAuthorizationRequest(callbackRequest(session, "state-1"))).isNull();
        assertThat(repository.loadAuthorizationRequest(callbackRequest(session, "state-2"))).isNotNull();
        assertThat(repository.loadAuthorizationRequest(callbackRequest(session, "state-" + (total - 1)))).isNotNull();
    }

    @Test
    void returnsNullWhenStateMissingOrUnknown() {
        MockHttpSession session = new MockHttpSession();
        save(session, authRequest("known-state"));

        MockHttpServletRequest noState = new MockHttpServletRequest();
        noState.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThat(repository.loadAuthorizationRequest(noState)).isNull();
        assertThat(repository.removeAuthorizationRequest(noState, response)).isNull();
        assertThat(repository.removeAuthorizationRequest(callbackRequest(session, "unknown-state"), response))
                .isNull();
        assertThat(repository.loadAuthorizationRequest(callbackRequest(session, "known-state"))).isNotNull();
    }

    private void save(MockHttpSession session, OAuth2AuthorizationRequest authRequest) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();
        repository.saveAuthorizationRequest(authRequest, request, response);
    }

    private static MockHttpServletRequest callbackRequest(MockHttpSession session, String state) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(session);
        request.setParameter(OAuth2ParameterNames.STATE, state);
        return request;
    }

    private static OAuth2AuthorizationRequest authRequest(String state) {
        return OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri("http://localhost:9000/oauth2/authorize")
                .clientId("seller-bff")
                .redirectUri("http://localhost:8080/login/oauth2/code/seller")
                .state(state)
                .build();
    }
}
