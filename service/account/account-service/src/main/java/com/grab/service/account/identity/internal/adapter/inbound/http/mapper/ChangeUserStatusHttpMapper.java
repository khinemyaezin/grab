package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.identity.application.model.write.ChangeUserStatusCommand;
import com.identity.domain.enums.UserStatus;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ChangeUserStatusHttpMapper {

    public abstract ChangeUserStatusCommand toCommand(String userId, String status);

    protected UserStatus mapStatus(String status) {
        return UserStatus.valueOf(status);
    }
}
