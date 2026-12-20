package com.grab.service.authorizationserver.domain.valueobject;

import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainError;
import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainException;

import java.nio.charset.StandardCharsets;

public record RawPassword(String value) {
    public static final int MIN_LENGTH = 8;
    public static final int MAX_UTF8_BYTES = 72;

    public RawPassword {
        if (value == null || value.length() < MIN_LENGTH) {
            AuthorizationDomainError error = new AuthorizationDomainError.InvalidPassword("TOO_SHORT");
            throw new AuthorizationDomainException(error, "Password must be at least 8 characters long.");
        }
        byte[] utf8 = value.getBytes(StandardCharsets.UTF_8);
        if (utf8.length > MAX_UTF8_BYTES) {
            AuthorizationDomainError error = new AuthorizationDomainError.InvalidPassword("TOO_LONG");
            throw new AuthorizationDomainException(error, "Password exceeds maximum allowed length.");
        }
    }

    @Override
    public String toString() {
        return "[REDACTED]";
    }
}
