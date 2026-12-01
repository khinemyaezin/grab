package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.merchant.MemberHttpResponse;
import com.merchant.application.model.write.ChangeMerchantMemberRoleCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.domain.valueobject.MerchantRole;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ChangeMerchantMemberRoleHttpMapper {

    public abstract ChangeMerchantMemberRoleCommand toCommand(
            String merchantId,
            String memberId,
            String actorId,
            String newRole
    );

    public abstract MemberHttpResponse toResponse(MerchantMemberResult result);

    protected MerchantRole mapRole(String role) {
        return role != null ? MerchantRole.of(role) : MerchantRole.of("MEMBER");
    }
}
