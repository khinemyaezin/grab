package com.grab.service.account.merchant.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.account.merchant.internal.config.MerchantReadTransactional;
import com.merchant.application.model.read.GetBusinessMerchantApplicationQuery;
import com.merchant.application.model.read.GetBusinessMerchantApplicationResult;
import com.merchant.application.port.inbound.GetBusinessMerchantApplicationUseCase;
import org.springframework.stereotype.Component;

@Component
public class GetBusinessMerchantApplicationQueryHandler
        implements QueryHandler<GetBusinessMerchantApplicationQuery, GetBusinessMerchantApplicationResult> {

    private final GetBusinessMerchantApplicationUseCase getBusinessMerchantApplicationUseCase;

    public GetBusinessMerchantApplicationQueryHandler(
            GetBusinessMerchantApplicationUseCase getBusinessMerchantApplicationUseCase) {
        this.getBusinessMerchantApplicationUseCase = getBusinessMerchantApplicationUseCase;
    }

    @Override
    @MerchantReadTransactional
    public GetBusinessMerchantApplicationResult handle(GetBusinessMerchantApplicationQuery query) {
        return getBusinessMerchantApplicationUseCase.execute(query);
    }

    @Override
    public Class<GetBusinessMerchantApplicationQuery> getQueryType() {
        return GetBusinessMerchantApplicationQuery.class;
    }
}
