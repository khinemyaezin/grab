package com.grab.service.contract.http.channel.region;

import java.util.Set;

public record RegionHttpResponse(
        String regionId,
        String name,
        String currencyCode,
        String status,
        Set<String> countryCodes
) {}
