package com.grab.service.authorizationserver.application.service;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.authorizationserver.application.port.inbound.RegisterAccountUseCase;
import com.grab.service.authorizationserver.application.port.outbound.PasswordVerifierPort;
import com.grab.service.authorizationserver.core.user.IamUser;
import com.grab.service.authorizationserver.core.user.IamUserRepository;
import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainError;
import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainException;
import com.grab.service.authorizationserver.domain.valueobject.Email;
import com.grab.service.authorizationserver.domain.valueobject.RawPassword;
import com.grab.service.authorizationserver.domain.valueobject.Username;
import com.grab.service.authorizationserver.port.outbound.ScimClientPort;
import com.grab.service.contract.http.account.scim.ScimEmail;
import com.grab.service.contract.http.account.scim.ScimName;
import com.grab.service.contract.http.account.scim.ScimUser;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class RegisterAccountService implements RegisterAccountUseCase {

    private static final Logger log = Loggers.getLogger(RegisterAccountService.class);
    private static final String DEFAULT_ROLE = "ROLE_USER";

    private final IamUserRepository users;
    private final PasswordVerifierPort passwordVerifier;
    private final ScimClientPort scimClient;

    public RegisterAccountService(
            IamUserRepository users,
            PasswordVerifierPort passwordVerifier,
            ScimClientPort scimClient
    ) {
        this.users = Objects.requireNonNull(users, "users is required");
        this.passwordVerifier = Objects.requireNonNull(passwordVerifier, "passwordVerifier is required");
        this.scimClient = Objects.requireNonNull(scimClient, "scimClient is required");
    }

    @Override
    public RegisterAccountResult register(RegisterAccountCommand command) {
        Email email = new Email(command.email());
        Username username = Username.ofOrDefault(command.username(), email);
        RawPassword rawPassword = new RawPassword(command.password());

        if (users.existsByEmail(email.value())) {
            AuthorizationDomainError error = new AuthorizationDomainError.EmailAlreadyExists(email.value());
            throw new AuthorizationDomainException(error, "An account with this email address already exists.");
        }
        if (users.existsByUsername(username.value())) {
            AuthorizationDomainError error = new AuthorizationDomainError.UsernameAlreadyExists(username.value());
            throw new AuthorizationDomainException(error, "An account with this username already exists.");
        }

        String iamUserId = UUID.randomUUID().toString();
        String passwordHash = passwordVerifier.encode(rawPassword.value());
        String firstName = trimOptional(command.firstName());
        String lastName = trimOptional(command.lastName());

        String platformUserId = provisionRemoteAccount(iamUserId, email.value(), firstName, lastName);

        Instant now = Instant.now();
        IamUser newUser = new IamUser(
                iamUserId,
                username.value(),
                email.value(),
                passwordHash,
                firstName,
                lastName,
                true,
                platformUserId,
                1L,
                Set.of(DEFAULT_ROLE),
                now,
                now
        );

        try {
            users.save(newUser);
        } catch (RuntimeException exception) {
            compensateRemoteProvision(iamUserId);
            log.warn("Local account persistence failed for iamUserId={}: {}", iamUserId, exception.getMessage());
            AuthorizationDomainError error = new AuthorizationDomainError.ProvisioningUnavailable();
            throw new AuthorizationDomainException(
                    error,
                    "Unable to complete account setup right now. Please try again.",
                    exception
            );
        }

        log.info("Registered user {} with platform ID {}", iamUserId, platformUserId);
        return new RegisterAccountResult(iamUserId, platformUserId, email.value(), username.value());
    }

    private String provisionRemoteAccount(String iamUserId, String email, String firstName, String lastName) {
        ScimName scimName = new ScimName(firstName, lastName);
        ScimEmail primaryEmail = new ScimEmail(email, "work", true);
        ScimUser scimRequest = new ScimUser(iamUserId, email, scimName, List.of(primaryEmail), true);
        try {
            ScimUser scimResponse = scimClient.provisionUser(scimRequest);
            if (scimResponse == null || scimResponse.id() == null || scimResponse.id().isBlank()) {
                log.warn("SCIM provisioning returned empty platform user ID for IAM user {}", iamUserId);
                AuthorizationDomainError error = new AuthorizationDomainError.ProvisioningUnavailable();
                throw new AuthorizationDomainException(
                        error,
                        "Unable to complete account setup right now. Please try again."
                );
            }
            return scimResponse.id();
        } catch (AuthorizationDomainException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            log.warn("Failed to provision user {} to account-service via SCIM during registration: {}",
                    iamUserId, exception.getMessage(), exception);
            AuthorizationDomainError error = new AuthorizationDomainError.ProvisioningUnavailable();
            throw new AuthorizationDomainException(
                    error,
                    "Unable to complete account setup right now. Please try again.",
                    exception
            );
        }
    }

    private void compensateRemoteProvision(String iamUserId) {
        try {
            scimClient.updateUserStatus(iamUserId, false);
        } catch (RuntimeException compensationError) {
            log.warn("Failed compensating deactivation for iamUserId={}: {}",
                    iamUserId, compensationError.getMessage());
        }
    }

    private static String trimOptional(String value) {
        if (value == null) {
            return null;
        }
        return value.trim();
    }
}
