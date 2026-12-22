package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.QuickListingContextResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.internal.query.model.SellerQuickListingQueries.GetQuickListingContextQuery;
import com.grab.service.sellerbff.internal.query.model.SellerQuickListingQueries.QuickListingContextResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class)
public abstract class GetQuickListingContextMapper {

    public GetQuickListingContextQuery toQuery(String merchantId) {
        return new GetQuickListingContextQuery(merchantId);
    }

    public abstract QuickListingContextResponse toResponse(QuickListingContextResult result);
}
