package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.write.DeleteProductCommand;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class DeleteProductHttpMapper {

    public abstract DeleteProductCommand toCommand(String merchantId, String productId);
}
