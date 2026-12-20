package com.grab.service.sellerbff.internal.adapter.outbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.channel.saleschannel.CreatePublishableKeyHttpRequest;
import com.grab.service.contract.http.channel.saleschannel.KeyResolutionHttpResponse;
import com.grab.service.contract.http.channel.saleschannel.ProvisionChannelHttpResponse;
import com.grab.service.contract.http.channel.saleschannel.PublishableKeyHttpResponse;
import com.grab.service.contract.http.channel.saleschannel.SalesChannelHttpResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerSalesChannelOutboundPort.ChannelOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerSalesChannelOutboundPort.CreatePublishableKeyRecord;
import com.grab.service.sellerbff.port.outbound.SellerSalesChannelOutboundPort.KeyResolutionOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerSalesChannelOutboundPort.ProvisionOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerSalesChannelOutboundPort.PublishableKeyOutboundResult;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class SalesChannelHttpClientMapper {

    public abstract ProvisionOutboundResult toProvisionResult(ProvisionChannelHttpResponse response);

    public abstract ChannelOutboundResult toChannelResult(SalesChannelHttpResponse response);

    public abstract List<ChannelOutboundResult> toChannelResultList(List<SalesChannelHttpResponse> responses);

    public abstract CreatePublishableKeyHttpRequest toCreateKeyRequest(CreatePublishableKeyRecord record);

    public abstract PublishableKeyOutboundResult toPublishableKeyResult(PublishableKeyHttpResponse response);

    public abstract KeyResolutionOutboundResult toKeyResolutionResult(KeyResolutionHttpResponse response);
}
