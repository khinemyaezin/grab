package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.GetBusinessMerchantApplicationResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.GetBusinessMerchantApplicationQuery;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.BusinessMerchantApplicationOutboundResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class)
public abstract class GetBusinessMerchantApplicationResponseMapper {

    public GetBusinessMerchantApplicationQuery toQuery(String applicantUserId) {
        return new GetBusinessMerchantApplicationQuery(applicantUserId);
    }

    public abstract GetBusinessMerchantApplicationResponse toResponse(BusinessMerchantApplicationOutboundResult result);
}
