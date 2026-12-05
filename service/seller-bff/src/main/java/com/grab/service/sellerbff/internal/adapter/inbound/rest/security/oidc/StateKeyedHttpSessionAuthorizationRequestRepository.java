package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.util.Assert;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

final class StateKeyedHttpSessionAuthorizationRequestRepository
        implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

    static final String SESSION_ATTR_AUTHORIZATION_REQUESTS =
            StateKeyedHttpSessionAuthorizationRequestRepository.class.getName() + ".AUTHORIZATION_REQUESTS";
    static final int MAX_PENDING_REQUESTS = 10;

    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
        Assert.notNull(request, "request cannot be null");
        String state = request.getParameter(OAuth2ParameterNames.STATE);
        if (state == null || state.isBlank()) {
            return null;
        }
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Map<String, OAuth2AuthorizationRequest> stored = readRequests(session);
        return stored.get(state);
    }

    @Override
    public void saveAuthorizationRequest(
            OAuth2AuthorizationRequest authorizationRequest,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        Assert.notNull(request, "request cannot be null");
        Assert.notNull(response, "response cannot be null");
        if (authorizationRequest == null) {
            removeAuthorizationRequest(request, response);
            return;
        }
        String state = authorizationRequest.getState();
        Assert.hasText(state, "authorizationRequest.state cannot be empty");

        HttpSession session = request.getSession(true);
        Map<String, OAuth2AuthorizationRequest> updated = new LinkedHashMap<>(readRequests(session));
        updated.remove(state);
        updated.put(state, authorizationRequest);
        evictOldestIfNeeded(updated);
        session.setAttribute(SESSION_ATTR_AUTHORIZATION_REQUESTS, updated);
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        Assert.notNull(request, "request cannot be null");
        Assert.notNull(response, "response cannot be null");
        String state = request.getParameter(OAuth2ParameterNames.STATE);
        if (state == null || state.isBlank()) {
            return null;
        }
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Map<String, OAuth2AuthorizationRequest> stored = readRequests(session);
        if (!stored.containsKey(state)) {
            return null;
        }
        Map<String, OAuth2AuthorizationRequest> remaining = new LinkedHashMap<>(stored);
        OAuth2AuthorizationRequest removed = remaining.remove(state);
        if (remaining.isEmpty()) {
            session.removeAttribute(SESSION_ATTR_AUTHORIZATION_REQUESTS);
        } else {
            session.setAttribute(SESSION_ATTR_AUTHORIZATION_REQUESTS, remaining);
        }
        return removed;
    }

    private static Map<String, OAuth2AuthorizationRequest> readRequests(HttpSession session) {
        Object attribute = session.getAttribute(SESSION_ATTR_AUTHORIZATION_REQUESTS);
        if (!(attribute instanceof Map<?, ?> rawMap)) {
            return Map.of();
        }
        Map<String, OAuth2AuthorizationRequest> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
            Object key = entry.getKey();
            Object value = entry.getValue();
            if (key instanceof String state && value instanceof OAuth2AuthorizationRequest authRequest) {
                result.put(state, authRequest);
            }
        }
        return result;
    }

    private static void evictOldestIfNeeded(Map<String, OAuth2AuthorizationRequest> requests) {
        Iterator<String> keys = requests.keySet().iterator();
        while (requests.size() > MAX_PENDING_REQUESTS && keys.hasNext()) {
            keys.next();
            keys.remove();
        }
    }
}
