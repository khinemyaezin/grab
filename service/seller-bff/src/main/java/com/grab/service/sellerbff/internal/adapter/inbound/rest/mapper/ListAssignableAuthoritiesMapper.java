package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerAuthorityOptionResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.ListAssignableMerchantAuthoritiesQuery;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.AuthorityOptionOutboundResult;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class)
public abstract class ListAssignableAuthoritiesMapper {

    public ListAssignableMerchantAuthoritiesQuery toQuery() {
        return new ListAssignableMerchantAuthoritiesQuery();
    }

    public abstract List<SellerAuthorityOptionResponse> toResponse(List<AuthorityOptionOutboundResult> results);

    public abstract SellerAuthorityOptionResponse toResponse(AuthorityOptionOutboundResult result);
}
