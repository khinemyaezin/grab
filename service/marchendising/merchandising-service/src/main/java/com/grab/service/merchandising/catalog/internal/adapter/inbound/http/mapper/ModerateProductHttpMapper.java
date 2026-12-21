package com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper;

import com.catalog.application.model.write.ModerateProductCommand;
import com.catalog.application.model.write.ModerateProductResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.catalog.ModerateProductHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.ModerateProductHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ModerateProductHttpMapper {

    @Mapping(target = "merchantId", source = "request.merchantId")
    @Mapping(target = "productId", source = "productId")
    @Mapping(target = "action", source = "request.action")
    @Mapping(target = "reason", source = "request.reason")
    @Mapping(target = "targetStatus", source = "request.targetStatus")
    public abstract ModerateProductCommand toCommand(String productId, ModerateProductHttpRequest request);

    public abstract ModerateProductHttpResponse toResponse(ModerateProductResult result);
}
