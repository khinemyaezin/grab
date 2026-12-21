package com.grab.service.contract.http.account.merchant;

import java.time.Instant;
import java.util.Map;

public record StorefrontMediaUploadHttpResponse(
        String url,
        String method,
        Map<String, String> requiredHeaders,
        String storageKey,
        Instant expiresAt
) {
    public StorefrontMediaUploadHttpResponse {
        requiredHeaders = requiredHeaders == null ? Map.of() : Map.copyOf(requiredHeaders);
    }
}
