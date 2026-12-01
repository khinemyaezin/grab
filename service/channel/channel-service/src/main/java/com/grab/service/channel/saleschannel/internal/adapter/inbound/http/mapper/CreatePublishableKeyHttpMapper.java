package com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.channel.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.channel.saleschannel.CreatePublishableKeyHttpRequest;
import com.grab.service.contract.http.channel.saleschannel.PublishableKeyHttpResponse;
import com.saleschannel.application.model.write.CreatePublishableKeyCommand;
import com.saleschannel.application.model.write.CreatePublishableKeyResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CreatePublishableKeyHttpMapper {

    @Mapping(target = "access", expression = "java(null)")
    public abstract CreatePublishableKeyCommand toCommand(CreatePublishableKeyHttpRequest request);

    public abstract PublishableKeyHttpResponse toResponse(CreatePublishableKeyResult result);
}
