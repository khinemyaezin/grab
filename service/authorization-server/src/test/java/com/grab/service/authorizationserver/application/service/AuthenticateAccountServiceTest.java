package com.grab.service.authorizationserver.application.service;

import com.grab.service.authorizationserver.application.port.inbound.AuthenticateAccountUseCase.AuthenticatedAccount;
import com.grab.service.authorizationserver.application.port.outbound.PasswordVerifierPort;
import com.grab.service.authorizationserver.core.user.IamUser;
import com.grab.service.authorizationserver.core.user.IamUserRepository;
import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainError;
import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthenticateAccountServiceTest {
    private IamUserRepository users;
    private PasswordVerifierPort passwordVerifier;
    private AuthenticateAccountService service;

    @BeforeEach
    void setUp() {
        users = mock(IamUserRepository.class);
        passwordVerifier = mock(PasswordVerifierPort.class);
        when(passwordVerifier.encode(anyString())).thenReturn("dummy-hash");
        service = new AuthenticateAccountService(users, passwordVerifier);
    }

    @Test
    void runsDummyVerificationAndThrowsGenericErrorWhenUserNotFound() {
        when(users.findByUsernameOrEmail("missing@shop.com")).thenReturn(Optional.empty());
        when(passwordVerifier.matches("secret", "dummy-hash")).thenReturn(false);

        assertThatThrownBy(() -> service.authenticate("missing@shop.com", "secret"))
                .isInstanceOf(AuthorizationDomainException.class)
                .hasMessage("Invalid email or password")
                .extracting(ex -> ((AuthorizationDomainException) ex).getMessageSource())
                .isInstanceOf(AuthorizationDomainError.InvalidCredentials.class);

        verify(passwordVerifier).matches(eq("secret"), eq("dummy-hash"));
    }

    @Test
    void rejectsDisabledAccount() {
        IamUser disabled = new IamUser(
                "iam-1", "alice", "alice@shop.com", "stored-hash", "Alice", "Shop",
                false, "plat-1", 1L, Set.of("ROLE_USER"), Instant.now(), Instant.now()
        );
        when(users.findByUsernameOrEmail("alice")).thenReturn(Optional.of(disabled));

        assertThatThrownBy(() -> service.authenticate("alice", "ValidPass1!"))
                .isInstanceOf(AuthorizationDomainException.class)
                .extracting(ex -> ((AuthorizationDomainException) ex).getMessageSource())
                .isInstanceOf(AuthorizationDomainError.AccountDisabled.class);
    }

    @Test
    void authenticatesActiveUserByUsernameOrEmail() {
        IamUser active = new IamUser(
                "iam-1", "alice", "alice@shop.com", "stored-hash", "Alice", "Shop",
                true, "plat-1", 3L, Set.of("ROLE_USER"), Instant.now(), Instant.now()
        );
        when(users.findByUsernameOrEmail("alice")).thenReturn(Optional.of(active));
        when(passwordVerifier.matches("ValidPass1!", "stored-hash")).thenReturn(true);

        AuthenticatedAccount result = service.authenticate("alice", "ValidPass1!");

        assertThat(result.iamUserId()).isEqualTo("iam-1");
        assertThat(result.authenticationVersion()).isEqualTo(3L);
        assertThat(result.authorities()).containsExactly("ROLE_USER");
    }
}
