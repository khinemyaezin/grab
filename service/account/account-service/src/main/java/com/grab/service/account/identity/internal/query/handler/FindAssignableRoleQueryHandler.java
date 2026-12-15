package com.grab.service.account.identity.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.account.identity.internal.config.IdentityReadTransactional;
import com.identity.application.model.read.FindAssignableRoleQuery;
import com.identity.application.model.write.RoleResult;
import com.identity.application.port.inbound.FindAssignableRoleUseCase;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class FindAssignableRoleQueryHandler
        implements QueryHandler<FindAssignableRoleQuery, Optional<RoleResult>> {

    private final FindAssignableRoleUseCase findAssignableRoleUseCase;

    public FindAssignableRoleQueryHandler(FindAssignableRoleUseCase findAssignableRoleUseCase) {
        this.findAssignableRoleUseCase = findAssignableRoleUseCase;
    }

    @Override
    @IdentityReadTransactional
    public Optional<RoleResult> handle(FindAssignableRoleQuery query) {
        return findAssignableRoleUseCase.execute(query);
    }

    @Override
    public Class<FindAssignableRoleQuery> getQueryType() {
        return FindAssignableRoleQuery.class;
    }
}
