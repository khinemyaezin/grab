package com.grab.security.core.scope;

import com.grab.framework.exception.DomainException;

import java.util.Objects;

public final class ScopeAuthorizationException extends DomainException {

    public ScopeAuthorizationException(ScopeAuthorizationError error, String defaultMessage) {
        super(Objects.requireNonNull(error, "error is required"), defaultMessage);
    }
}
