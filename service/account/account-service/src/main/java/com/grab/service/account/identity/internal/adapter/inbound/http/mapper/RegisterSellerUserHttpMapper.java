package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.RegisterSellerUserHttpRequest;
import com.grab.service.contract.http.account.identity.SellerRegistrationHttpResponse;
import com.identity.application.model.write.RegisterCommand;
import com.identity.application.model.write.UserProfileResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class RegisterSellerUserHttpMapper {

    public abstract RegisterCommand toCommand(RegisterSellerUserHttpRequest request);

    @Mapping(target = "status", constant = "CREATED")
    @Mapping(target = "userStatus", source = "status")
    public abstract SellerRegistrationHttpResponse toResponse(UserProfileResult result);
}
