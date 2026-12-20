package com.grab.service.contract.http.channel.saleschannel;

import java.time.Instant;

public record PublishableKeyHttpResponse(
        String keyId,
        String salesChannelId,
        String label,
        String rawToken,
        String displayPrefix,
        Instant createdAt
) {}
