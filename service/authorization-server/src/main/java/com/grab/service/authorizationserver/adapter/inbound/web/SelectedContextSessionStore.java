package com.grab.service.authorizationserver.adapter.inbound.web;

import com.grab.service.authorizationserver.core.user.SelectedContext;
import com.grab.service.authorizationserver.core.user.SelectedContextProvider;
import jakarta.servlet.http.HttpServletRequest;

import java.util.Optional;

public interface SelectedContextSessionStore extends SelectedContextProvider {
    Optional<SelectedContext> find(HttpServletRequest request);

    void save(HttpServletRequest request, SelectedContext context);

    void saveAndMarkJustSelected(HttpServletRequest request, SelectedContext context);

    boolean consumeJustSelected(HttpServletRequest request);

    void clear(HttpServletRequest request);
}
