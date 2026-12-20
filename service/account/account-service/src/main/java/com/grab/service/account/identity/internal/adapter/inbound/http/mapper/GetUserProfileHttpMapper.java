package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.UserDetailHttpResponse;
import com.identity.application.model.read.GetUserProfileQuery;
import com.identity.application.model.read.GetUserProfileResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetUserProfileHttpMapper {

    public abstract GetUserProfileQuery toQuery(String userId);

    public abstract UserDetailHttpResponse toResponse(GetUserProfileResult result);

    protected abstract UserDetailHttpResponse.AccessContextInfo toContextInfo(GetUserProfileResult.AccessContextInfo info);
}
