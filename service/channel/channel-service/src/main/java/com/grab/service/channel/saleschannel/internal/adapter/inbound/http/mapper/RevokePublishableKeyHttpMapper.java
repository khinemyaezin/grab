package com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.channel.internal.config.CentralMapperConfig;
import com.saleschannel.application.model.write.RevokePublishableKeyCommand;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class RevokePublishableKeyHttpMapper {

    @Mapping(target = "access", expression = "java(null)")
    public abstract RevokePublishableKeyCommand toCommand(String salesChannelId, String keyId);
}
