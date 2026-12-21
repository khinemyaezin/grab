package com.identity.domain.valueobject;

import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RawPasswordTest {

    @Test
    void acceptsValidPasswordAndRedactsToString() {
        RawPassword password = new RawPassword("StrongPass1!");
        assertThat(password.value()).isEqualTo("StrongPass1!");
        assertThat(password.toString()).isEqualTo("[REDACTED]");
    }

    @Test
    void rejectsPasswordShorterThanEightCharacters() {
        assertThatThrownBy(() -> new RawPassword("short7!"))
                .isInstanceOf(IdentityDomainValidationException.class)
                .extracting(ex -> ((IdentityDomainValidationException) ex).getMessageSource())
                .isEqualTo(new IdentityDomainError.InvalidPassword("TOO_SHORT"));
    }

    @Test
    void rejectsPasswordExceeding72Utf8Bytes() {
        String tooLong = "a".repeat(73);
        assertThatThrownBy(() -> new RawPassword(tooLong))
                .isInstanceOf(IdentityDomainValidationException.class)
                .extracting(ex -> ((IdentityDomainValidationException) ex).getMessageSource())
                .isEqualTo(new IdentityDomainError.InvalidPassword("TOO_LONG"));
    }

    @Test
    void checksCredentialByteLimitWithoutEnforcingMinimumLength() {
        assertThat(RawPassword.isWithinCredentialByteLimit("abc")).isTrue();
        assertThat(RawPassword.isWithinCredentialByteLimit("a".repeat(72))).isTrue();
        assertThat(RawPassword.isWithinCredentialByteLimit("a".repeat(73))).isFalse();
        assertThat(RawPassword.isWithinCredentialByteLimit(null)).isFalse();
    }
}
