package com.grab.service.authorizationserver.domain.valueobject;

import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainError;
import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainException;

public record Username(String value) {

    public Username {
        if (value == null || value.isBlank()) {
            AuthorizationDomainError error = new AuthorizationDomainError.InvalidUsername(value);
            throw new AuthorizationDomainException(error, "Username must not be blank.");
        }
        value = value.trim();
    }

    public static Username ofOrDefault(String rawUsername, Email fallbackEmail) {
        if (rawUsername == null || rawUsername.isBlank()) {
            return new Username(fallbackEmail.value());
        }
        return new Username(rawUsername);
    }
}
