package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class HttpSessionPendingContextSwitchStore implements PendingContextSwitchStore {
    private static final String SESSION_ATTR_PENDING_ASSIGNMENT_ID = "SELLER_PENDING_CONTEXT_ASSIGNMENT_ID";

    @Override
    public void store(HttpServletRequest request, String assignmentId) {
        if (assignmentId == null || assignmentId.isBlank()) {
            clear(request);
            return;
        }
        HttpSession session = request.getSession(true);
        session.setAttribute(SESSION_ATTR_PENDING_ASSIGNMENT_ID, assignmentId);
    }

    @Override
    public Optional<String> consume(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return Optional.empty();
        }
        Object rawValue = session.getAttribute(SESSION_ATTR_PENDING_ASSIGNMENT_ID);
        session.removeAttribute(SESSION_ATTR_PENDING_ASSIGNMENT_ID);
        if (rawValue instanceof String assignmentId && !assignmentId.isBlank()) {
            return Optional.of(assignmentId);
        }
        return Optional.empty();
    }

    @Override
    public void clear(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(SESSION_ATTR_PENDING_ASSIGNMENT_ID);
        }
    }
}
