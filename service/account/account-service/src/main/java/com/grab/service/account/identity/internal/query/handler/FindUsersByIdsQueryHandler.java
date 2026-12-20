package com.grab.service.account.identity.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.account.identity.internal.config.IdentityReadTransactional;
import com.identity.application.model.read.FindUsersByIdsQuery;
import com.identity.application.model.read.IdentityUserSummary;
import com.identity.application.port.inbound.FindUsersByIdsUseCase;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class FindUsersByIdsQueryHandler
        implements QueryHandler<FindUsersByIdsQuery, Map<String, IdentityUserSummary>> {

    private final FindUsersByIdsUseCase findUsersByIdsUseCase;

    public FindUsersByIdsQueryHandler(FindUsersByIdsUseCase findUsersByIdsUseCase) {
        this.findUsersByIdsUseCase = findUsersByIdsUseCase;
    }

    @Override
    @IdentityReadTransactional
    public Map<String, IdentityUserSummary> handle(FindUsersByIdsQuery query) {
        return findUsersByIdsUseCase.execute(query);
    }

    @Override
    public Class<FindUsersByIdsQuery> getQueryType() {
        return FindUsersByIdsQuery.class;
    }
}
