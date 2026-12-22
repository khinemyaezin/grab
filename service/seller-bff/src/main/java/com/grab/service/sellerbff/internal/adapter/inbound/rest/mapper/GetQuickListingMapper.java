package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.QuickListingDetailResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.internal.query.model.SellerQuickListingQueries.GetQuickListingQuery;
import com.grab.service.sellerbff.internal.query.model.SellerQuickListingQueries.QuickListingDetailResult;
import com.grab.service.sellerbff.internal.query.model.SellerQuickListingQueries.QuickListingMediaResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class)
public abstract class GetQuickListingMapper {

    public GetQuickListingQuery toQuery(String merchantId, String productId) {
        return new GetQuickListingQuery(merchantId, productId);
    }

    public abstract QuickListingDetailResponse toResponse(QuickListingDetailResult result);

    protected abstract ProductResponse.Media toMedia(QuickListingMediaResult media);
}
