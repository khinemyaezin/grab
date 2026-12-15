package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantInvitationResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.ListMyPendingMerchantInvitationsQuery;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantInvitationOutboundResult;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class)
public abstract class ListMyPendingMerchantInvitationsMapper {

    public ListMyPendingMerchantInvitationsQuery toQuery() {
        return new ListMyPendingMerchantInvitationsQuery();
    }

    public abstract List<MerchantInvitationResponse> toResponse(List<MerchantInvitationOutboundResult> results);

    public abstract MerchantInvitationResponse toResponse(MerchantInvitationOutboundResult result);
}
