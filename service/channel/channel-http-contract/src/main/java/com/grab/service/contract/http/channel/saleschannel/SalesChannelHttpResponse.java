package com.grab.service.contract.http.channel.saleschannel;

public record SalesChannelHttpResponse(
        String salesChannelId,
        String name,
        String type,
        String owner,
        String merchantId,
        String status,
        String defaultRegionName,
        String defaultCurrencyCode
) {}
