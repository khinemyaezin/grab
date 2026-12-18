package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerAuthorityOptionResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.ListAssignableMerchantAuthoritiesQuery;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.AuthorityOptionOutboundResult;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ListAssignableAuthoritiesMapper {

    public ListAssignableMerchantAuthoritiesQuery toQuery(String merchantId) {
        return new ListAssignableMerchantAuthoritiesQuery(merchantId);
    }

    public abstract List<SellerAuthorityOptionResponse> toResponse(List<AuthorityOptionOutboundResult> results);

    public abstract SellerAuthorityOptionResponse toResponse(AuthorityOptionOutboundResult result);
}
