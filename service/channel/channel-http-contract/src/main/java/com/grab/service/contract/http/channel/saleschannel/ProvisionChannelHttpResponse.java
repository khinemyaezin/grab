package com.grab.service.contract.http.channel.saleschannel;

public record ProvisionChannelHttpResponse(
        String salesChannelId,
        boolean created
) {}
