package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.GetBusinessMerchantApplicationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetBusinessMerchantApplicationResponseMapper;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.GetBusinessMerchantApplicationQuery;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.BusinessMerchantApplicationOutboundResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class SellerBusinessMerchantApplicationQueryService {

    private final QueryBus queryBus;
    private final GetBusinessMerchantApplicationResponseMapper mapper;

    public SellerBusinessMerchantApplicationQueryService(
            @Qualifier("sellerQueryBus") QueryBus queryBus,
            GetBusinessMerchantApplicationResponseMapper mapper
    ) {
        this.queryBus = queryBus;
        this.mapper = mapper;
    }

    public GetBusinessMerchantApplicationResponse getBusinessApplication(String applicantUserId) {
        GetBusinessMerchantApplicationQuery query = mapper.toQuery(applicantUserId);
        BusinessMerchantApplicationOutboundResult result = queryBus.dispatch(query);
        return mapper.toResponse(result);
    }
}
