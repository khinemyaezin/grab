package com.grab.service.checkout.cart.internal.adapter.inbound.http.mapper;

import com.cart.application.model.read.CartResult;
import com.cart.application.model.read.GetCurrentCartQuery;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.checkout.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.checkout.cart.CartHttpResponse;
import com.grab.service.contract.http.checkout.cart.CartHttpResponse.CartLineHttpResponse;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetCurrentCartHttpMapper {

    public abstract GetCurrentCartQuery toQuery(String guestToken, String salesChannelId, String regionId);

    public abstract CartHttpResponse toResponse(CartResult result);

    protected abstract CartLineHttpResponse toLineResponse(CartResult.CartLineResult line);
}
