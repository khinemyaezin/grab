package com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.channel.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.channel.saleschannel.KeyResolutionHttpResponse;
import com.saleschannel.application.model.read.ResolvePublishableKeyQuery;
import com.saleschannel.application.model.read.ResolvedPublishableKeyView;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ResolvePublishableKeyHttpMapper {

    public ResolvePublishableKeyQuery toQuery(String rawToken) {
        return new ResolvePublishableKeyQuery(rawToken);
    }

    public abstract KeyResolutionHttpResponse toResponse(ResolvedPublishableKeyView view);
}
