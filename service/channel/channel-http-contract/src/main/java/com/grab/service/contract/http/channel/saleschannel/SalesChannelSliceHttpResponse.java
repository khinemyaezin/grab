package com.grab.service.contract.http.channel.saleschannel;

public record SalesChannelSliceHttpResponse(
        String salesChannelId,
        String channelType,
        String status,
        String merchantId
) {}
