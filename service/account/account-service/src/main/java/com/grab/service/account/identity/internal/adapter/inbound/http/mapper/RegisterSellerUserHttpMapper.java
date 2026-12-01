package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.RegisterSellerUserHttpRequest;
import com.identity.application.model.write.RegisterCommand;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class RegisterSellerUserHttpMapper {

    public abstract RegisterCommand toCommand(RegisterSellerUserHttpRequest request);
}
