package com.grab.service.account.identity.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.account.identity.internal.config.IdentityReadTransactional;
import com.identity.application.model.read.ListPendingAccessInvitationsByEmailQuery;
import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.port.inbound.ListPendingAccessInvitationsByEmailUseCase;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ListPendingAccessInvitationsByEmailQueryHandler
        implements QueryHandler<ListPendingAccessInvitationsByEmailQuery, List<AccessInvitationResult>> {

    private final ListPendingAccessInvitationsByEmailUseCase useCase;

    public ListPendingAccessInvitationsByEmailQueryHandler(ListPendingAccessInvitationsByEmailUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    @IdentityReadTransactional
    public List<AccessInvitationResult> handle(ListPendingAccessInvitationsByEmailQuery query) {
        return useCase.execute(query);
    }

    @Override
    public Class<ListPendingAccessInvitationsByEmailQuery> getQueryType() {
        return ListPendingAccessInvitationsByEmailQuery.class;
    }
}
