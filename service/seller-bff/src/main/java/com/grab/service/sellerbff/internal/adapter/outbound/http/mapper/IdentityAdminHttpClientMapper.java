package com.grab.service.sellerbff.internal.adapter.outbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.account.identity.AccessAssignmentHttpResponse;
import com.grab.service.contract.http.account.identity.AccessContextHttpResponse;
import com.grab.service.contract.http.account.identity.AuthTokensHttpResponse;
import com.grab.service.contract.http.account.identity.CreateRoleHttpRequest;
import com.grab.service.contract.http.account.identity.RoleItemHttpResponse;
import com.grab.service.contract.http.account.identity.RoleSuggestionHttpResponse;
import com.grab.service.contract.http.account.identity.UserDetailHttpResponse;
import com.grab.service.contract.http.account.identity.UserSummaryHttpResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateRoleRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.AccessAssignmentResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.AccessContextResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleSearchResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerAuthResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerUserProfileResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.UserProfileDetailResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class IdentityAdminHttpClientMapper {

    public abstract UserProfileDetailResponse toUserDetailResponse(UserDetailHttpResponse response);

    protected abstract UserProfileDetailResponse.AccessContextInfo toUserContextInfo(UserDetailHttpResponse.AccessContextInfo info);

    public abstract List<SellerUserProfileResponse> toUserSummaryList(List<UserSummaryHttpResponse> responses);

    @Mapping(target = "roleCode", source = "code")
    public abstract CreateRoleHttpRequest toCreateRoleRequest(CreateRoleRequest request);

    public abstract RoleResponse toRoleResponse(RoleItemHttpResponse response);

    public abstract List<RoleResponse> toRoleResponseList(List<RoleItemHttpResponse> responses);

    public abstract List<RoleSearchResponse> toRoleSearchList(List<RoleSuggestionHttpResponse> responses);

    public abstract AccessAssignmentResponse toAssignmentResponse(AccessAssignmentHttpResponse response);

    public abstract List<AccessAssignmentResponse> toAssignmentResponseList(List<AccessAssignmentHttpResponse> responses);

    public abstract List<AccessContextResponse> toContextResponseList(List<AccessContextHttpResponse> responses);

    public abstract SellerAuthResponse toAuthResponse(AuthTokensHttpResponse response);
}
