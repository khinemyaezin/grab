package com.grab.service.sellerbff.internal.adapter.outbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.account.identity.AccessAssignmentHttpResponse;
import com.grab.service.contract.http.account.identity.AccessContextHttpResponse;
import com.grab.service.contract.http.account.identity.AssignableAuthorityHttpResponse;
import com.grab.service.contract.http.account.identity.AuthTokensHttpResponse;
import com.grab.service.contract.http.account.identity.CreateRoleHttpRequest;
import com.grab.service.contract.http.account.identity.RoleItemHttpResponse;
import com.grab.service.contract.http.account.identity.RolePageHttpResponse;
import com.grab.service.contract.http.account.identity.RoleSuggestionHttpResponse;
import com.grab.service.contract.http.account.identity.UserDetailHttpResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.AccessAssignmentOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.AccessContextOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.AuthorityOptionOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.CreateRoleRecord;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.RoleOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.RolePageOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.RoleSearchOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.SellerAuthOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.UserProfileDetailOutboundResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class IdentityAdminHttpClientMapper {

    public abstract UserProfileDetailOutboundResult toUserDetailResult(UserDetailHttpResponse response);

    protected abstract UserProfileDetailOutboundResult.AccessContextInfoOutboundResult toUserContextInfo(
            UserDetailHttpResponse.AccessContextInfo info
    );

    @Mapping(target = "roleCode", source = "code")
    public abstract CreateRoleHttpRequest toCreateRoleRequest(CreateRoleRecord request);

    public abstract RoleOutboundResult toRoleResult(RoleItemHttpResponse response);

    public abstract List<RoleOutboundResult> toRoleResultList(List<RoleItemHttpResponse> responses);

    public abstract RolePageOutboundResult toRolePageResult(RolePageHttpResponse response);

    public abstract List<RoleSearchOutboundResult> toRoleSearchList(List<RoleSuggestionHttpResponse> responses);

    public abstract List<AuthorityOptionOutboundResult> toAuthorityOptionList(
            List<AssignableAuthorityHttpResponse> responses
    );

    public abstract AccessAssignmentOutboundResult toAssignmentResult(AccessAssignmentHttpResponse response);

    public abstract List<AccessAssignmentOutboundResult> toAssignmentResultList(List<AccessAssignmentHttpResponse> responses);

    public abstract List<AccessContextOutboundResult> toContextResultList(List<AccessContextHttpResponse> responses);

    public abstract SellerAuthOutboundResult toAuthResult(AuthTokensHttpResponse response);
}
