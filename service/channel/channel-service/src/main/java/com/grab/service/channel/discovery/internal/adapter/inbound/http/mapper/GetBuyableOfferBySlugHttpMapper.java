package com.grab.service.channel.discovery.internal.adapter.inbound.http.mapper;

import com.grab.discovery.application.model.read.BuyableOfferResult;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.channel.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.channel.discovery.StorefrontOfferHttpResponse;
import com.grab.service.contract.http.channel.discovery.VariantOfferHttpResponse;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetBuyableOfferBySlugHttpMapper {

    public abstract StorefrontOfferHttpResponse toResponse(BuyableOfferResult result);

    protected abstract VariantOfferHttpResponse toVariantResponse(BuyableOfferResult.VariantOffer variant);
}
