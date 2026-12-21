package com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.channel.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.channel.saleschannel.ProvisionChannelHttpResponse;
import com.saleschannel.application.model.write.ProvisionMerchantWebsiteChannelCommand;
import com.saleschannel.application.model.write.ProvisionSalesChannelResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ProvisionSalesChannelHttpMapper {

    @Mapping(target = "merchantType", ignore = true)
    @Mapping(source = "countryCode", target = "primaryMarketCountryCode")
    public abstract ProvisionMerchantWebsiteChannelCommand toCommand(String merchantId, String countryCode);

    public abstract ProvisionChannelHttpResponse toResponse(ProvisionSalesChannelResult result);
}
