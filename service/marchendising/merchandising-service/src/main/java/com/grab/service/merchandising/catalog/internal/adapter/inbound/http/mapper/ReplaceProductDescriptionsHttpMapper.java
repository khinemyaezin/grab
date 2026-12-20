package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.write.ProductDescriptionsResult;
import com.catalog.application.model.write.ReplaceProductDescriptionsCommand;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.ProductDescriptionsHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ReplaceProductDescriptionsHttpRequest;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ReplaceProductDescriptionsHttpMapper {

    public abstract ReplaceProductDescriptionsCommand toCommand(ReplaceProductDescriptionsHttpRequest request);

    public abstract ProductDescriptionsHttpResponse toResponse(ProductDescriptionsResult result);
}
