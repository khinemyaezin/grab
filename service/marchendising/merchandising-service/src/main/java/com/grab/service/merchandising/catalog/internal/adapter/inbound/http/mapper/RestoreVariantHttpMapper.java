package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.write.RestoreVariantCommand;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class RestoreVariantHttpMapper {

    public abstract RestoreVariantCommand toCommand(String merchantId, String productId, String variantId);
}
