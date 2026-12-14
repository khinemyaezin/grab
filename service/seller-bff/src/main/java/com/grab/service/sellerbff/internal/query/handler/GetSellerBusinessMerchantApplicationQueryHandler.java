package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.GetBusinessMerchantApplicationQuery;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.BusinessMerchantApplicationOutboundResult;
import org.springframework.stereotype.Component;

@Component
public class GetSellerBusinessMerchantApplicationQueryHandler
        implements QueryHandler<GetBusinessMerchantApplicationQuery, BusinessMerchantApplicationOutboundResult> {

    private final SellerMerchantOutboundPort outboundPort;

    public GetSellerBusinessMerchantApplicationQueryHandler(SellerMerchantOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public BusinessMerchantApplicationOutboundResult handle(GetBusinessMerchantApplicationQuery query) {
        return outboundPort.getBusinessApplication(query.applicantUserId());
    }

    @Override
    public Class<GetBusinessMerchantApplicationQuery> getQueryType() {
        return GetBusinessMerchantApplicationQuery.class;
    }
}
