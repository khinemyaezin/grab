package com.identity.application.model.read;

import com.grab.framework.cqrs.query.Query;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;

import java.util.Optional;

public record ResolvePlatformUserQuery(
        String issuer,
        String userId,
        AccessContext accessContext
) implements Query<Optional<AuthenticatedActor>> {
}

