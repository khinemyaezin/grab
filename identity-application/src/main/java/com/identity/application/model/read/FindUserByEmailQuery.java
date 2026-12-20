package com.identity.application.model.read;

import com.grab.framework.cqrs.query.Query;

import java.util.Optional;

public record FindUserByEmailQuery(
        String email
) implements Query<Optional<IdentityUserSummary>> {
}
