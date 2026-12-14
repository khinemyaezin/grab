package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.AccessContextResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.CurrentUserProfileResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerAuthResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.AccessContextOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.SellerAuthOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.UserProfileDetailOutboundResult;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class SellerSessionIdentityMapper {

    public abstract List<AccessContextResponse> toAccessContextResponseList(List<AccessContextOutboundResult> results);

    public abstract SellerAuthResponse toSellerAuthResponse(SellerAuthOutboundResult result);

    public abstract List<CurrentUserProfileResponse.AccessContextInfo> toProfileContextInfoList(
            List<UserProfileDetailOutboundResult.AccessContextInfoOutboundResult> results
    );
}
