package com.grab.service.channel.discovery.internal.adapter.inbound.http.mapper;

import com.grab.discovery.application.model.read.BuyableOfferResult;
import com.grab.discovery.application.model.read.ResolveShoppingContextResult;
import com.grab.discovery.application.model.read.SearchBuyableOffersQuery;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.channel.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.channel.discovery.StorefrontOfferHttpResponse;
import com.grab.service.contract.http.channel.discovery.StorefrontSearchHttpRequest;
import com.grab.service.contract.http.channel.discovery.VariantOfferHttpResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.data.domain.PageRequest;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class, imports = PageRequest.class)
public abstract class SearchBuyableOffersHttpMapper {

    @Mapping(target = "context", source = "ctxResult.context")
    @Mapping(target = "regionServed", source = "ctxResult.regionServed")
    @Mapping(target = "keyword", source = "request.keyword")
    @Mapping(target = "categoryId", source = "request.categoryId")
    @Mapping(target = "condition", source = "request.condition")
    @Mapping(target = "pageable", expression = "java(PageRequest.of(request.page(), request.size()))")
    public abstract SearchBuyableOffersQuery toQuery(ResolveShoppingContextResult ctxResult, StorefrontSearchHttpRequest request);

    public abstract StorefrontOfferHttpResponse toResponse(BuyableOfferResult result);

    protected abstract VariantOfferHttpResponse toVariantResponse(BuyableOfferResult.VariantOffer variant);
}
