package com.identity.application.port.inbound;

import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;

import java.util.Optional;
import java.util.Set;

public interface IdentityLookupUseCase {

    Optional<AuthenticatedActor> resolveByPlatformUserId(String issuer, String userId, AccessContext accessContext);

    Optional<AuthenticatedActor> resolveByExternalIdentity(
            String issuer,
            String subject,
            Set<String> entitlements,
            AccessContext accessContext
    );
}
