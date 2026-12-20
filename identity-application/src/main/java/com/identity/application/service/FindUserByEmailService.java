package com.identity.application.service;

import com.identity.application.model.read.FindUserByEmailQuery;
import com.identity.application.model.read.IdentityUserSummary;
import com.identity.application.port.inbound.FindUserByEmailUseCase;
import com.identity.application.port.outbound.UserQueryPort;
import lombok.RequiredArgsConstructor;

import java.util.Locale;
import java.util.Optional;

@RequiredArgsConstructor
public class FindUserByEmailService implements FindUserByEmailUseCase {

    private final UserQueryPort userQueryPort;

    @Override
    public Optional<IdentityUserSummary> execute(FindUserByEmailQuery query) {
        if (query == null || query.email() == null || query.email().isBlank()) {
            return Optional.empty();
        }
        String normalizedEmail = query.email().trim().toLowerCase(Locale.ROOT);
        return userQueryPort.findByEmail(normalizedEmail);
    }
}
