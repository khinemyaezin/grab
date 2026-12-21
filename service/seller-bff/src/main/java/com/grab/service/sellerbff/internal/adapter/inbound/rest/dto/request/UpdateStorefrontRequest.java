package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request;

public record UpdateStorefrontRequest(
        String name,
        String slug,
        String bio,
        String logoStorageKey,
        String bannerStorageKey
) {}
