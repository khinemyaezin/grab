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
import java.util.Set;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class InviteMerchantMemberHttpMapper {

    @Mapping(source = "request.merchantId", target = "merchantId")
    @Mapping(source = "request.actorId", target = "actorId")
    @Mapping(source = "request.targetUserId", target = "targetUserId")
    @Mapping(source = "request.targetEmail", target = "targetEmail")
    @Mapping(source = "request.role", target = "role")
    @Mapping(target = "expiresAt", expression = "java(request.expiresAt() != null ? request.expiresAt() : Instant.now().plusSeconds(86400 * 7))")
    @Mapping(source = "actorRoleCodes", target = "actorRoleCodes")
    @Mapping(source = "request.scopeKey", target = "scopeKey")
    @Mapping(source = "request.scopeId", target = "scopeId")
    public abstract InviteMerchantMemberCommand toCommand(InviteMemberHttpRequest request, Set<String> actorRoleCodes);

    public abstract MemberHttpResponse toResponse(MerchantMemberResult result);

    protected MerchantRole mapRole(String role) {
        return role != null ? MerchantRole.of(role) : MerchantRole.of("MEMBER");
    }
}
