package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.ListMyPendingMerchantInvitationsQuery;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantInvitationOutboundResult;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ListMyPendingMerchantInvitationsQueryHandler
        implements QueryHandler<ListMyPendingMerchantInvitationsQuery, List<MerchantInvitationOutboundResult>> {

    private final SellerMerchantOutboundPort outboundPort;

    public ListMyPendingMerchantInvitationsQueryHandler(SellerMerchantOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public List<MerchantInvitationOutboundResult> handle(ListMyPendingMerchantInvitationsQuery query) {
        return outboundPort.listMyPendingInvitations();
    }

    @Override
    public Class<ListMyPendingMerchantInvitationsQuery> getQueryType() {
        return ListMyPendingMerchantInvitationsQuery.class;
    }
}
