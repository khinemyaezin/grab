package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.write.CreateStagedMediaUploadCommand;
import com.catalog.application.model.write.ProductMediaUploadResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.CreateStagedMediaUploadHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.ProductMediaUploadHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CreateStagedMediaUploadHttpMapper {

    public abstract CreateStagedMediaUploadCommand toCommand(CreateStagedMediaUploadHttpRequest request);

    public abstract ProductMediaUploadHttpResponse toResponse(ProductMediaUploadResult result);
}
