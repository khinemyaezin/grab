package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.QuickListingContextResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.QuickListingDetailResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetQuickListingContextMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetQuickListingMapper;
import com.grab.service.sellerbff.internal.query.model.SellerQuickListingQueries.GetQuickListingContextQuery;
import com.grab.service.sellerbff.internal.query.model.SellerQuickListingQueries.GetQuickListingQuery;
import com.grab.service.sellerbff.internal.query.model.SellerQuickListingQueries.QuickListingContextResult;
import com.grab.service.sellerbff.internal.query.model.SellerQuickListingQueries.QuickListingDetailResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class SellerQuickListingQueryService {

    private final QueryBus queryBus;
    private final GetQuickListingContextMapper contextMapper;
    private final GetQuickListingMapper detailMapper;

    public SellerQuickListingQueryService(
            @Qualifier("sellerQueryBus") QueryBus queryBus,
            GetQuickListingContextMapper contextMapper,
            GetQuickListingMapper detailMapper
    ) {
        this.queryBus = queryBus;
        this.contextMapper = contextMapper;
        this.detailMapper = detailMapper;
    }

    public QuickListingContextResponse getContext(String merchantId) {
        GetQuickListingContextQuery query = contextMapper.toQuery(merchantId);
        QuickListingContextResult result = queryBus.dispatch(query);
        return contextMapper.toResponse(result);
    }

    public Optional<QuickListingDetailResponse> getQuickListing(String merchantId, String productId) {
        GetQuickListingQuery query = detailMapper.toQuery(merchantId, productId);
        Optional<QuickListingDetailResult> result = queryBus.dispatch(query);
        return result.map(detailMapper::toResponse);
    }
}
