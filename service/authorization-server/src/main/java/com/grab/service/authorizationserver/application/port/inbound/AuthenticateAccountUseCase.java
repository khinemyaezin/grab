package com.grab.service.authorizationserver.application.port.inbound;

import java.util.Set;

public interface AuthenticateAccountUseCase {

    AuthenticatedAccount authenticate(String identifier, String rawPassword);

    record AuthenticatedAccount(
            String iamUserId,
            long authenticationVersion,
            Set<String> authorities
    ) {
        public AuthenticatedAccount {
            authorities = authorities == null ? Set.of() : Set.copyOf(authorities);
        }
    }
}
