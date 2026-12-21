package com.grab.service.authorizationserver.application.service;

import com.grab.service.authorizationserver.application.port.inbound.RegisterAccountUseCase.RegisterAccountCommand;
import com.grab.service.authorizationserver.application.port.inbound.RegisterAccountUseCase.RegisterAccountResult;
import com.grab.service.authorizationserver.application.port.outbound.PasswordVerifierPort;
import com.grab.service.authorizationserver.core.user.IamUser;
import com.grab.service.authorizationserver.core.user.IamUserRepository;
import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainError;
import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainException;
import com.grab.service.authorizationserver.port.outbound.ScimClientPort;
import com.grab.service.contract.http.account.scim.ScimEmail;
import com.grab.service.contract.http.account.scim.ScimName;
import com.grab.service.contract.http.account.scim.ScimUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RegisterAccountServiceTest {
    private IamUserRepository users;
    private PasswordVerifierPort passwordVerifier;
    private ScimClientPort scimClient;
    private RegisterAccountService service;

    @BeforeEach
    void setUp() {
        users = mock(IamUserRepository.class);
        passwordVerifier = mock(PasswordVerifierPort.class);
        scimClient = mock(ScimClientPort.class);
        service = new RegisterAccountService(users, passwordVerifier, scimClient);
    }

    @Test
    void rejectsInvalidEmailAndShortPassword() {
        RegisterAccountCommand badEmail = new RegisterAccountCommand("bad-email", "user1", "ValidPass1!", "A", "B");
        assertThatThrownBy(() -> service.register(badEmail))
                .isInstanceOf(AuthorizationDomainException.class)
                .extracting(ex -> ((AuthorizationDomainException) ex).getMessageSource())
                .isInstanceOf(AuthorizationDomainError.InvalidEmail.class);

        RegisterAccountCommand shortPw = new RegisterAccountCommand("a@b.com", "user1", "short", "A", "B");
        assertThatThrownBy(() -> service.register(shortPw))
                .isInstanceOf(AuthorizationDomainException.class)
                .extracting(ex -> ((AuthorizationDomainException) ex).getMessageSource())
                .isInstanceOf(AuthorizationDomainError.InvalidPassword.class);

        verifyNoInteractions(users, passwordVerifier, scimClient);
    }

    @Test
    void normalizesEmailAndDefaultsUsernameToNormalizedEmail() {
        when(users.existsByEmail("alice@shop.com")).thenReturn(false);
        when(users.existsByUsername("alice@shop.com")).thenReturn(false);
        when(passwordVerifier.encode("ValidPass123!")).thenReturn("hashed");
        ScimUser scimResponse = new ScimUser(
                List.of(ScimUser.SCHEMA_URI), "plat-1", "iam-1", "alice@shop.com",
                new ScimName("Alice", "Shop"), List.of(new ScimEmail("alice@shop.com", "work", true)),
                true, null
        );
        when(scimClient.provisionUser(any(ScimUser.class))).thenReturn(scimResponse);

        RegisterAccountResult result = service.register(
                new RegisterAccountCommand("  Alice@Shop.com  ", "  ", "ValidPass123!", "Alice", "Shop")
        );

        assertThat(result.email()).isEqualTo("alice@shop.com");
        assertThat(result.username()).isEqualTo("alice@shop.com");

        ArgumentCaptor<IamUser> captor = ArgumentCaptor.forClass(IamUser.class);
        verify(users).save(captor.capture());
        assertThat(captor.getValue().email()).isEqualTo("alice@shop.com");
        assertThat(captor.getValue().username()).isEqualTo("alice@shop.com");
    }

    @Test
    void rejectsDuplicateEmailOrUsernameBeforeProvisioning() {
        when(users.existsByEmail("jane@example.com")).thenReturn(true);
        assertThatThrownBy(() -> service.register(
                new RegisterAccountCommand("jane@example.com", "user1", "ValidPass123!", "Jane", "Doe")
        ))
                .isInstanceOf(AuthorizationDomainException.class)
                .extracting(ex -> ((AuthorizationDomainException) ex).getMessageSource())
                .isInstanceOf(AuthorizationDomainError.EmailAlreadyExists.class);

        when(users.existsByEmail("jane@example.com")).thenReturn(false);
        when(users.existsByUsername("user1")).thenReturn(true);
        assertThatThrownBy(() -> service.register(
                new RegisterAccountCommand("jane@example.com", "user1", "ValidPass123!", "Jane", "Doe")
        ))
                .isInstanceOf(AuthorizationDomainException.class)
                .extracting(ex -> ((AuthorizationDomainException) ex).getMessageSource())
                .isInstanceOf(AuthorizationDomainError.UsernameAlreadyExists.class);

        verifyNoInteractions(passwordVerifier, scimClient);
    }

    @Test
    void compensatesRemoteAccountWhenLocalSaveFails() {
        when(users.existsByEmail("jane@example.com")).thenReturn(false);
        when(users.existsByUsername("user1")).thenReturn(false);
        when(passwordVerifier.encode("ValidPass123!")).thenReturn("hashed");
        ScimUser scimResponse = new ScimUser(
                List.of(ScimUser.SCHEMA_URI), "plat-1", "iam-1", "jane@example.com",
                new ScimName("Jane", "Doe"), List.of(new ScimEmail("jane@example.com", "work", true)),
                true, null
        );
        when(scimClient.provisionUser(any(ScimUser.class))).thenReturn(scimResponse);
        when(users.save(any(IamUser.class))).thenThrow(new RuntimeException("DB write failed"));

        assertThatThrownBy(() -> service.register(
                new RegisterAccountCommand("jane@example.com", "user1", "ValidPass123!", "Jane", "Doe")
        ))
                .isInstanceOf(AuthorizationDomainException.class)
                .extracting(ex -> ((AuthorizationDomainException) ex).getMessageSource())
                .isInstanceOf(AuthorizationDomainError.ProvisioningUnavailable.class);

        verify(scimClient).updateUserStatus(any(String.class), eq(false));
    }

    @Test
    void abortsWithoutSavingWhenScimProvisioningFails() {
        when(users.existsByEmail("jane@example.com")).thenReturn(false);
        when(users.existsByUsername("user1")).thenReturn(false);
        when(passwordVerifier.encode("ValidPass123!")).thenReturn("hashed");
        when(scimClient.provisionUser(any(ScimUser.class))).thenThrow(new RuntimeException("SCIM down"));

        assertThatThrownBy(() -> service.register(
                new RegisterAccountCommand("jane@example.com", "user1", "ValidPass123!", "Jane", "Doe")
        ))
                .isInstanceOf(AuthorizationDomainException.class)
                .extracting(ex -> ((AuthorizationDomainException) ex).getMessageSource())
                .isInstanceOf(AuthorizationDomainError.ProvisioningUnavailable.class);

        verify(users, never()).save(any());
    }
}
