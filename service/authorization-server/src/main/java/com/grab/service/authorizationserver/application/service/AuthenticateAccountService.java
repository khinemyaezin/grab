package com.grab.service.authorizationserver.application.service;

import com.grab.service.authorizationserver.application.port.inbound.AuthenticateAccountUseCase;
import com.grab.service.authorizationserver.application.port.outbound.PasswordVerifierPort;
import com.grab.service.authorizationserver.core.user.IamUser;
import com.grab.service.authorizationserver.core.user.IamUserRepository;
import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainError;
import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainException;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class AuthenticateAccountService implements AuthenticateAccountUseCase {

    private final IamUserRepository users;
    private final PasswordVerifierPort passwordVerifier;
    private final String dummyHash;

    public AuthenticateAccountService(IamUserRepository users, PasswordVerifierPort passwordVerifier) {
        this.users = Objects.requireNonNull(users, "users is required");
        this.passwordVerifier = Objects.requireNonNull(passwordVerifier, "passwordVerifier is required");
        String randomSeed = UUID.randomUUID().toString();
        this.dummyHash = passwordVerifier.encode(randomSeed);
    }

    @Override
    public AuthenticatedAccount authenticate(String identifier, String rawPassword) {
        Optional<IamUser> found = users.findByUsernameOrEmail(identifier);
        if (found.isEmpty()) {
            String candidate = rawPassword == null ? "" : rawPassword;
            passwordVerifier.matches(candidate, dummyHash);
            throw invalidCredentials();
        }
        IamUser user = found.get();
        if (!user.enabled()) {
            AuthorizationDomainError error = new AuthorizationDomainError.AccountDisabled();
            throw new AuthorizationDomainException(error, "Account is disabled");
        }
        if (rawPassword == null || !passwordVerifier.matches(rawPassword, user.passwordHash())) {
            throw invalidCredentials();
        }
        return new AuthenticatedAccount(user.id(), user.authenticationVersion(), user.authorities());
    }

    private static AuthorizationDomainException invalidCredentials() {
        AuthorizationDomainError error = new AuthorizationDomainError.InvalidCredentials();
        return new AuthorizationDomainException(error, "Invalid email or password");
    }
}
