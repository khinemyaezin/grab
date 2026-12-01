package com.grab.service.contract.http.channel.saleschannel;

public record CreatePublishableKeyHttpRequest(
        String salesChannelId,
        String label
) {}
