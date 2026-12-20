package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.merchant.MemberHttpResponse;
import com.merchant.application.model.write.AcceptMerchantMemberInvitationCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class AcceptMerchantMemberInvitationHttpMapper {

    @Mapping(target = "acceptanceToken", expression = "java(null)")
    public abstract AcceptMerchantMemberInvitationCommand toCommand(
            String merchantId,
            String memberId,
            String actorUserId,
            String actorEmail
    );

    public abstract MemberHttpResponse toResponse(MerchantMemberResult result);
}
