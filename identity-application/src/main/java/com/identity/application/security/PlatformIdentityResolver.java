package com.identity.application.security;

import com.grab.security.core.AuthenticatedActor;

public interface PlatformIdentityResolver {
    AuthenticatedActor resolve(ExternalPrincipal principal);
    String localIssuer();
}
