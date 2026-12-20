package com.grab.service.account.identity.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.account.identity.internal.config.IdentityReadTransactional;
import com.identity.application.model.read.FindUserByEmailQuery;
import com.identity.application.model.read.IdentityUserSummary;
import com.identity.application.port.inbound.FindUserByEmailUseCase;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class FindUserByEmailQueryHandler
        implements QueryHandler<FindUserByEmailQuery, Optional<IdentityUserSummary>> {

    private final FindUserByEmailUseCase findUserByEmailUseCase;

    public FindUserByEmailQueryHandler(FindUserByEmailUseCase findUserByEmailUseCase) {
        this.findUserByEmailUseCase = findUserByEmailUseCase;
    }

    @Override
    @IdentityReadTransactional
    public Optional<IdentityUserSummary> handle(FindUserByEmailQuery query) {
        return findUserByEmailUseCase.execute(query);
    }

    @Override
    public Class<FindUserByEmailQuery> getQueryType() {
        return FindUserByEmailQuery.class;
    }
}
