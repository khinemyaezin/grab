package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.write.ProductMediaResult;
import com.catalog.application.model.write.ReplaceProductMediaCommand;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.ProductMediaHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ReplaceProductMediaHttpRequest;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ReplaceProductMediaHttpMapper {

    public abstract ReplaceProductMediaCommand toCommand(ReplaceProductMediaHttpRequest request);

    public abstract ProductMediaHttpResponse toResponse(ProductMediaResult result);
}
