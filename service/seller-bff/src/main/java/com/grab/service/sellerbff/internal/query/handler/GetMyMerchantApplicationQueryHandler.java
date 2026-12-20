package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.GetMyMerchantApplicationQuery;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantOutboundResult;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class GetMyMerchantApplicationQueryHandler
        implements QueryHandler<GetMyMerchantApplicationQuery, Optional<MerchantOutboundResult>> {

    private final SellerMerchantOutboundPort outboundPort;

    public GetMyMerchantApplicationQueryHandler(SellerMerchantOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public Optional<MerchantOutboundResult> handle(GetMyMerchantApplicationQuery query) {
        return outboundPort.findMyApplicationById(query.applicationId());
    }

    @Override
    public Class<GetMyMerchantApplicationQuery> getQueryType() {
        return GetMyMerchantApplicationQuery.class;
    }
}
