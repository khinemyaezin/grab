package com.grab.service.sellerbff.internal.adapter.outbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.account.identity.AccessContextHttpResponse;
import com.grab.service.contract.http.account.identity.AuthTokensHttpResponse;
import com.grab.service.contract.http.account.identity.UserDetailHttpResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.AccessContextOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.SellerAuthOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.UserProfileDetailOutboundResult;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class IdentityAdminHttpClientMapper {

    public abstract UserProfileDetailOutboundResult toUserDetailResult(UserDetailHttpResponse response);

    protected abstract UserProfileDetailOutboundResult.AccessContextInfoOutboundResult toUserContextInfo(
            UserDetailHttpResponse.AccessContextInfo info
    );

    public abstract List<AccessContextOutboundResult> toContextResultList(List<AccessContextHttpResponse> responses);

    public abstract SellerAuthOutboundResult toAuthResult(AuthTokensHttpResponse response);
}
