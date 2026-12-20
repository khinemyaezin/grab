package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.AcceptMerchantInvitationRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantMemberResponse;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.AcceptSellerMerchantInvitationByTokenCommand;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantMemberOutboundResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class)
public abstract class AcceptSellerMerchantInvitationByTokenMapper {

    public abstract AcceptSellerMerchantInvitationByTokenCommand toCommand(AcceptMerchantInvitationRequest request);

    public abstract MerchantMemberResponse toResponse(MerchantMemberOutboundResult result);
}
