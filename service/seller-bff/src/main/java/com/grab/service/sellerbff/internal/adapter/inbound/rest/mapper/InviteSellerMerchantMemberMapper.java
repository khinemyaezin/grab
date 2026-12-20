package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.InviteMemberRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantMemberResponse;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.InviteSellerMerchantMemberCommand;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantMemberOutboundResult;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class)
public abstract class InviteSellerMerchantMemberMapper {

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "actorId", source = "actorId")
    @Mapping(target = "targetUserId", source = "request.targetUserId")
    @Mapping(target = "targetEmail", source = "request.email")
    @Mapping(target = "role", source = "request.role")
    @Mapping(target = "expiresAt", source = "request.expiresAt")
    @Mapping(target = "scopeKey", source = "scopeKey")
    @Mapping(target = "scopeId", source = "scopeId")
    public abstract InviteSellerMerchantMemberCommand toCommand(
            String merchantId,
            String actorId,
            String scopeKey,
            String scopeId,
            InviteMemberRequest request
    );

    public abstract MerchantMemberResponse toResponse(MerchantMemberOutboundResult result);
}

