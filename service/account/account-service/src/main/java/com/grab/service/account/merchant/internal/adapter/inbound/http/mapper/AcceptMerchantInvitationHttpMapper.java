package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.merchant.AcceptMerchantInvitationHttpRequest;
import com.grab.service.contract.http.account.merchant.MemberHttpResponse;
import com.merchant.application.model.write.AcceptMerchantMemberInvitationCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class AcceptMerchantInvitationHttpMapper {

    @Mapping(target = "merchantId", expression = "java(null)")
    @Mapping(source = "request.invitationId", target = "memberId")
    @Mapping(source = "request.acceptanceToken", target = "acceptanceToken")
    @Mapping(source = "actorUserId", target = "actorUserId")
    @Mapping(source = "actorEmail", target = "actorEmail")
    public abstract AcceptMerchantMemberInvitationCommand toCommand(
            AcceptMerchantInvitationHttpRequest request,
            String actorUserId,
            String actorEmail
    );

    public abstract MemberHttpResponse toResponse(MerchantMemberResult result);
}
