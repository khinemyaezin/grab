package com.identity.application.service;

import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.identity.application.port.inbound.IdentityLookupUseCase;
import com.identity.application.port.outbound.IdentityLookupQueryPort;
import lombok.RequiredArgsConstructor;

import java.util.Optional;
import java.util.Set;

@RequiredArgsConstructor
public class IdentityLookupService implements IdentityLookupUseCase {

    private final IdentityLookupQueryPort identityLookupQueryPort;

    @Override
    public Optional<AuthenticatedActor> resolveByPlatformUserId(String issuer, String userId, AccessContext accessContext) {
        return identityLookupQueryPort.resolveByPlatformUserId(issuer, userId, accessContext);
    }

    @Override
    public Optional<AuthenticatedActor> resolveByExternalIdentity(
            String issuer,
            String subject,
            Set<String> entitlements,
            AccessContext accessContext
    ) {
        return identityLookupQueryPort.resolveByExternalIdentity(issuer, subject, entitlements, accessContext);
    }
}
