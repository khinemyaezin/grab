package com.identity.application.port.inbound;

import com.identity.application.model.read.FindUserByEmailQuery;
import com.identity.application.model.read.IdentityUserSummary;

import java.util.Optional;

public interface FindUserByEmailUseCase {
    Optional<IdentityUserSummary> execute(FindUserByEmailQuery query);
}
