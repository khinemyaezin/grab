package com.grab.service.contract.http.merchandising.catalog;

import java.time.Instant;
import java.util.Map;

public record ProductMediaUploadHttpResponse(
        String url,
        String method,
        Map<String, String> requiredHeaders,
        String storageKey,
        Instant expiresAt
) {}
