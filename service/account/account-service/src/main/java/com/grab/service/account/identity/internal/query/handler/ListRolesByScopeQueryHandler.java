package com.grab.service.account.identity.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.account.identity.internal.config.IdentityReadTransactional;
import com.identity.application.model.read.ListRolesByScopeQuery;
import com.identity.application.model.read.ListRolesResult;
import com.identity.application.port.inbound.ListRolesByScopeUseCase;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ListRolesByScopeQueryHandler
        implements QueryHandler<ListRolesByScopeQuery, List<ListRolesResult>> {

    private final ListRolesByScopeUseCase listRolesByScopeUseCase;

    public ListRolesByScopeQueryHandler(ListRolesByScopeUseCase listRolesByScopeUseCase) {
        this.listRolesByScopeUseCase = listRolesByScopeUseCase;
    }

    @Override
    @IdentityReadTransactional
    public List<ListRolesResult> handle(ListRolesByScopeQuery query) {
        return listRolesByScopeUseCase.execute(query);
    }

    @Override
    public Class<ListRolesByScopeQuery> getQueryType() {
        return ListRolesByScopeQuery.class;
    }
}
