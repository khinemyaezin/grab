package com.grab.service.authorizationserver.application.service;

import com.grab.service.authorizationserver.application.port.inbound.RevokeScopeAuthorizationsUseCase;
import com.grab.service.authorizationserver.application.port.outbound.ScopeSessionRevokerPort;
import com.grab.service.authorizationserver.core.user.IamAccessContextRepository;
import com.grab.service.authorizationserver.core.user.IamUser;
import com.grab.service.authorizationserver.core.user.IamUserRepository;

import java.util.Objects;
import java.util.Optional;

public final class RevokeScopeAuthorizationsService implements RevokeScopeAuthorizationsUseCase {

    private final IamUserRepository users;
    private final IamAccessContextRepository accessContexts;
    private final ScopeSessionRevokerPort sessionRevoker;

    public RevokeScopeAuthorizationsService(
            IamUserRepository users,
            IamAccessContextRepository accessContexts,
            ScopeSessionRevokerPort sessionRevoker
    ) {
        this.users = Objects.requireNonNull(users, "users is required");
        this.accessContexts = Objects.requireNonNull(accessContexts, "accessContexts is required");
        this.sessionRevoker = Objects.requireNonNull(sessionRevoker, "sessionRevoker is required");
    }

    @Override
    public void revoke(RevokeScopeCommand command) {
        Optional<IamUser> userOptional = users.findByPlatformUserId(command.platformUserId());
        if (userOptional.isEmpty()) {
            userOptional = users.findById(command.platformUserId());
        }
        if (userOptional.isEmpty()) {
            return;
        }
        IamUser iamUser = userOptional.get();
        String iamUserId = iamUser.id();
        accessContexts.deleteByUserIdAndScope(iamUserId, command.scopeKey(), command.scopeId());
        sessionRevoker.revokeByUserAndScope(iamUserId, command.scopeKey(), command.scopeId());
    }
}
