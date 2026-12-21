package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response;

import java.time.Instant;
import java.util.Map;

public record StorefrontMediaUploadResponse(
        String url,
        String method,
        Map<String, String> requiredHeaders,
        String storageKey,
        Instant expiresAt
) {
    public StorefrontMediaUploadResponse {
        requiredHeaders = requiredHeaders == null ? Map.of() : Map.copyOf(requiredHeaders);
    }
}
