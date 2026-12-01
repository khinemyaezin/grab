package com.grab.service.contract.http.channel.saleschannel;

public record KeyResolutionHttpResponse(
        String salesChannelId,
        boolean channelEnabled,
        boolean keyActive
) {}
