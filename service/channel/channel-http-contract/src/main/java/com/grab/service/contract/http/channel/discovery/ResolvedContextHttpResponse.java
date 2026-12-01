package com.grab.service.contract.http.channel.discovery;

public record ResolvedContextHttpResponse(
        String salesChannelId,
        String regionId,
        String countryCode,
        String currencyCode,
        String locale,
        boolean regionServed
) {}
