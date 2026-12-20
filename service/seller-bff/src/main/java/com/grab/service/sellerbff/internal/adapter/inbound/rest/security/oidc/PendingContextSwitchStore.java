package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Optional;

public interface PendingContextSwitchStore {
    void store(HttpServletRequest request, String assignmentId);

    Optional<String> consume(HttpServletRequest request);

    void clear(HttpServletRequest request);
}
