package com.grab.service.authorizationserver.domain.exception;

import com.grab.framework.exception.DomainException;

public class AuthorizationDomainException extends DomainException {

    public AuthorizationDomainException(AuthorizationDomainError error, String message) {
        super(error, message);
    }

    public AuthorizationDomainException(AuthorizationDomainError error, String message, Throwable cause) {
        super(error, message, cause);
    }

    @Override
    public AuthorizationDomainError getMessageSource() {
        return (AuthorizationDomainError) super.getMessageSource();
    }
}
