package com.grab.service.authorizationserver.application.service;

import com.grab.service.authorizationserver.application.port.inbound.ResolveLiveIssuerSessionUseCase;
import com.grab.service.authorizationserver.core.user.IamUser;
import com.grab.service.authorizationserver.core.user.IamUserRepository;

import java.util.Objects;
import java.util.Optional;

public final class ResolveLiveIssuerSessionService implements ResolveLiveIssuerSessionUseCase {

    private final IamUserRepository users;

    public ResolveLiveIssuerSessionService(IamUserRepository users) {
        this.users = Objects.requireNonNull(users, "users is required");
    }

    @Override
    public boolean isSessionLive(String iamUserId, long loginVersion) {
        if (iamUserId == null || iamUserId.isBlank()) {
            return false;
        }
        Optional<IamUser> found = users.findById(iamUserId);
        if (found.isEmpty()) {
            return false;
        }
        IamUser user = found.get();
        return user.enabled() && user.authenticationVersion() == loginVersion;
    }
}
