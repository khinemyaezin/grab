package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.write.DeleteCategoryCommand;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class DeleteCategoryHttpMapper {

    public abstract DeleteCategoryCommand toCommand(String categoryId);
}
