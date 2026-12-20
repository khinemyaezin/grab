package com.grab.service.authorizationserver.application.port.inbound;

public interface RevokeScopeAuthorizationsUseCase {

    void revoke(RevokeScopeCommand command);

    record RevokeScopeCommand(
            String platformUserId,
            String scopeKey,
            String scopeId
    ) {
    }
}
