package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.merchant.PublicStorefrontHttpResponse;
import com.merchant.application.model.read.PublicStorefrontView;
import com.merchant.application.model.read.ResolveStorefrontBySlugQuery;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ResolveStorefrontBySlugHttpMapper {

    public abstract ResolveStorefrontBySlugQuery toQuery(String slug);

    @Mapping(source = "merchantType", target = "sellerType")
    public abstract PublicStorefrontHttpResponse toResponse(PublicStorefrontView view);
}
