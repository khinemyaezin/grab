package com.merchant.application.model.write;

import java.time.Instant;
import java.util.Map;

public record StorefrontMediaUploadResult(
        String url,
        String method,
        Map<String, String> requiredHeaders,
        String storageKey,
        Instant expiresAt
) {
    public StorefrontMediaUploadResult {
        requiredHeaders = requiredHeaders == null ? Map.of() : Map.copyOf(requiredHeaders);
    }
}
