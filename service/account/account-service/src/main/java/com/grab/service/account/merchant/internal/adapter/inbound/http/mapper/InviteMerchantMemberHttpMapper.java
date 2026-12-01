package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.merchant.InviteMemberHttpRequest;
import com.grab.service.contract.http.account.merchant.MemberHttpResponse;
import com.merchant.application.model.write.InviteMerchantMemberCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.domain.valueobject.MerchantRole;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.Instant;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class InviteMerchantMemberHttpMapper {

    @Mapping(target = "expiresAt", expression = "java(request.expiresAt() != null ? request.expiresAt() : Instant.now().plusSeconds(86400 * 7))")
    public abstract InviteMerchantMemberCommand toCommand(InviteMemberHttpRequest request);

    public abstract MemberHttpResponse toResponse(MerchantMemberResult result);

    protected MerchantRole mapRole(String role) {
        return role != null ? MerchantRole.of(role) : MerchantRole.of("MEMBER");
    }
}
