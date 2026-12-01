package com.grab.service.sellerbff.internal.adapter.outbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.account.identity.RegisterSellerUserHttpRequest;
import com.grab.service.contract.http.account.identity.SellerRegistrationHttpResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerAuthOutboundPort.SellerUserRegistrationResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class SellerAuthHttpClientMapper {

    public abstract RegisterSellerUserHttpRequest toRequest(String email, String password);

    public abstract SellerUserRegistrationResult toResult(SellerRegistrationHttpResponse response);
}
