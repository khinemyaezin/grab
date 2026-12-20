package com.grab.service.account.identity.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.account.identity.internal.config.IdentityReadTransactional;
import com.identity.application.model.read.ListPendingAccessInvitationsByScopeQuery;
import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.port.inbound.ListPendingAccessInvitationsByScopeUseCase;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ListPendingAccessInvitationsByScopeQueryHandler
        implements QueryHandler<ListPendingAccessInvitationsByScopeQuery, List<AccessInvitationResult>> {

    private final ListPendingAccessInvitationsByScopeUseCase useCase;

    public ListPendingAccessInvitationsByScopeQueryHandler(ListPendingAccessInvitationsByScopeUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    @IdentityReadTransactional
    public List<AccessInvitationResult> handle(ListPendingAccessInvitationsByScopeQuery query) {
        return useCase.execute(query);
    }

    @Override
    public Class<ListPendingAccessInvitationsByScopeQuery> getQueryType() {
        return ListPendingAccessInvitationsByScopeQuery.class;
    }
}
