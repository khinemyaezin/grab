package com.grab.service.authorizationserver.adapter.inbound.web;

import com.grab.service.authorizationserver.core.user.SelectedContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Optional;

@Component
public class HttpSessionSelectedContextStore implements SelectedContextSessionStore {
    private static final String SESSION_ATTR_SELECTED_CONTEXT = "SELECTED_ACCESS_CONTEXT";
    private static final String SESSION_ATTR_CONTEXT_JUST_SELECTED = "SELECTED_ACCESS_CONTEXT_JUST_SELECTED";

    @Override
    public Optional<SelectedContext> current() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletAttrs) {
            HttpServletRequest request = servletAttrs.getRequest();
            return find(request);
        }
        return Optional.empty();
    }

    @Override
    public Optional<SelectedContext> find(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return Optional.empty();
        }
        Object rawValue = session.getAttribute(SESSION_ATTR_SELECTED_CONTEXT);
        if (rawValue instanceof SelectedContext selected) {
            return Optional.of(selected);
        }
        return Optional.empty();
    }

    @Override
    public void save(HttpServletRequest request, SelectedContext context) {
        HttpSession session = request.getSession(true);
        session.setAttribute(SESSION_ATTR_SELECTED_CONTEXT, context);
    }

    @Override
    public void saveAndMarkJustSelected(HttpServletRequest request, SelectedContext context) {
        HttpSession session = request.getSession(true);
        session.setAttribute(SESSION_ATTR_SELECTED_CONTEXT, context);
        session.setAttribute(SESSION_ATTR_CONTEXT_JUST_SELECTED, Boolean.TRUE);
    }

    @Override
    public boolean consumeJustSelected(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        Object flag = session.getAttribute(SESSION_ATTR_CONTEXT_JUST_SELECTED);
        if (Boolean.TRUE.equals(flag)) {
            session.removeAttribute(SESSION_ATTR_CONTEXT_JUST_SELECTED);
            return true;
        }
        return false;
    }

    @Override
    public void clear(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(SESSION_ATTR_SELECTED_CONTEXT);
        }
    }
}
