package com.grab.service.authorizationserver.domain.valueobject;

import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainError;
import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainException;

import java.util.Locale;
import java.util.regex.Pattern;

public record Email(String value) {
    private static final Pattern FORMAT = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    public Email {
        String supplied = value;
        if (value == null || !FORMAT.matcher(value.trim()).matches()) {
            AuthorizationDomainError error = new AuthorizationDomainError.InvalidEmail(supplied);
            throw new AuthorizationDomainException(error, "Please provide a valid email address.");
        }
        value = value.trim().toLowerCase(Locale.ROOT);
    }
}
