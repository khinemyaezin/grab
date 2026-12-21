package com.identity.domain.valueobject;

import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;

import java.nio.charset.StandardCharsets;

public record RawPassword(String value) {
    public static final int MIN_LENGTH = 8;
    public static final int MAX_UTF8_BYTES = 72;

    public RawPassword {
        if (value == null || value.length() < MIN_LENGTH) {
            IdentityDomainError error = new IdentityDomainError.InvalidPassword("TOO_SHORT");
            throw new IdentityDomainValidationException(error, "Password must be at least 8 characters long");
        }
        byte[] utf8 = value.getBytes(StandardCharsets.UTF_8);
        if (utf8.length > MAX_UTF8_BYTES) {
            IdentityDomainError error = new IdentityDomainError.InvalidPassword("TOO_LONG");
            throw new IdentityDomainValidationException(error, "Password exceeds maximum length");
        }
    }

    public static boolean isWithinCredentialByteLimit(String candidate) {
        if (candidate == null) {
            return false;
        }
        byte[] utf8 = candidate.getBytes(StandardCharsets.UTF_8);
        return utf8.length <= MAX_UTF8_BYTES;
    }

    @Override
    public String toString() {
        return "[REDACTED]";
    }
}
