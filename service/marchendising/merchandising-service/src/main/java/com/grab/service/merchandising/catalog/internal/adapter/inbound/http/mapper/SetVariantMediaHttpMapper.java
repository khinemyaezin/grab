package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.write.SetVariantMediaCommand;
import com.catalog.application.model.write.SetVariantMediaResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.SetVariantMediaHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.SetVariantMediaHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class SetVariantMediaHttpMapper {

    public abstract SetVariantMediaCommand toCommand(SetVariantMediaHttpRequest request);

    public abstract SetVariantMediaHttpResponse toResponse(SetVariantMediaResult result);
}
