package com.grab.service.account.merchant.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.account.merchant.internal.config.MerchantReadTransactional;
import com.merchant.application.model.read.ListMyPendingInvitationsQuery;
import com.merchant.application.model.write.MerchantInvitationResult;
import com.merchant.application.port.inbound.ListMyPendingInvitationsUseCase;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ListMyPendingInvitationsQueryHandler
        implements QueryHandler<ListMyPendingInvitationsQuery, List<MerchantInvitationResult>> {

    private final ListMyPendingInvitationsUseCase listMyPendingInvitationsUseCase;

    public ListMyPendingInvitationsQueryHandler(ListMyPendingInvitationsUseCase listMyPendingInvitationsUseCase) {
        this.listMyPendingInvitationsUseCase = listMyPendingInvitationsUseCase;
    }

    @Override
    @MerchantReadTransactional
    public List<MerchantInvitationResult> handle(ListMyPendingInvitationsQuery query) {
        return listMyPendingInvitationsUseCase.execute(query);
    }

    @Override
    public Class<ListMyPendingInvitationsQuery> getQueryType() {
        return ListMyPendingInvitationsQuery.class;
    }
}
